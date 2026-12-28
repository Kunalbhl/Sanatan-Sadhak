package com.example.ui.screens.festival

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.FestivalEntity
import com.example.ui.screens.SourceDiscussion
import com.example.ui.viewmodel.AiMitraViewModel
import com.example.ui.viewmodel.SadhakViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
/** Upcoming festivals from the live calendar, with a countdown, Ask Mitra, discussion and a learn-more link. */
@Composable
fun FestivalCompanionScreen(viewModel: SadhakViewModel, onBack: () -> Unit, aiViewModel: AiMitraViewModel = androidx.lifecycle.viewmodel.compose.viewModel()) {
    val context = LocalContext.current
    val isEng by viewModel.isEnglish.collectAsState()
    val userRole by viewModel.userRole.collectAsState()
    val all by viewModel.getAllFestivals().collectAsState(initial = emptyList())
    val fmt = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }
    val todayStr = remember { fmt.format(Date()) }
    val upcoming = remember(all) { all.filter { it.date >= todayStr }.sortedBy { it.date }.take(12) }
    var selected by remember { mutableStateOf<FestivalEntity?>(null) }

    fun t(en: String, hi: String) = if (isEng) en else hi
    fun daysLeft(f: FestivalEntity): Long {
        val d = fmt.parse(f.date) ?: return 0
        val today = fmt.parse(todayStr) ?: return 0
        return TimeUnit.MILLISECONDS.toDays(d.time - today.time)
    }

    LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                TextButton(onClick = { if (selected != null) selected = null else onBack() }) { Text(t("Back", "वापस")) }
                Spacer(Modifier.weight(1f))
                Text(t("Festivals", "त्योहार"), fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.weight(1f)); Spacer(Modifier.width(56.dp))
            }
        }
        val sel = selected
        if (sel == null) {
            if (upcoming.isEmpty()) item { Text(t("No upcoming festivals found yet. Open the Panchang calendar once to load them.", "अभी कोई आगामी त्योहार नहीं मिला। लोड करने के लिए एक बार पंचांग कैलेंडर खोलें।")) }
            items(upcoming) { f ->
                Card(onClick = { selected = f }, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp)) {
                        Text(f.name, fontWeight = FontWeight.Bold)
                        val n = daysLeft(f)
                        Text(f.date + "  ·  " + if (n == 0L) t("Today", "आज") else t("in $n days", "$n दिन में"), fontSize = 13.sp)
                    }
                }
            }
        } else {
            item {
                Text(sel.name, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                val n = daysLeft(sel)
                Text(sel.date + "  ·  " + if (n == 0L) t("Today", "आज") else t("in $n days", "$n दिन में"))
            }
            if (sel.significance.isNotBlank()) item { Text(sel.significance, fontSize = 14.sp) }
            if (sel.fastingRituals.isNotBlank()) item { Text(sel.fastingRituals, fontSize = 14.sp) }
            item {
                Button(onClick = {
                    val q = if (isEng) "Explain the significance of ${sel.name} and how to observe it respectfully at home." else "${sel.name} का महत्व और घर पर इसे श्रद्धा से कैसे मनाएँ, बताइए।"
                    aiViewModel.sendMessage(q, userRole)
                    viewModel.setScreen("Chat")
                }, modifier = Modifier.fillMaxWidth()) { Text(t("Ask Mitra about this festival", "मित्र से इस त्योहार के बारे में पूछें")) }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = {
                    val url = "https://${if (isEng) "en" else "hi"}.wikipedia.org/w/index.php?search=" + Uri.encode(sel.name)
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                }, modifier = Modifier.fillMaxWidth()) { Text(t("Learn more", "और जानें")) }
            }
            item { SourceDiscussion(viewModel = viewModel, sourceType = "festival", sourceId = sel.date + sel.name, sourceTitle = sel.name) }
        }
    }
}
