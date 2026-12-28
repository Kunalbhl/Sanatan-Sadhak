package com.example.ui.screens.ritual

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.viewmodel.HomeViewModel
import com.example.ui.viewmodel.PanchangViewModel
import com.example.ui.viewmodel.SadhakViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** A guided, five-step morning practice that only uses live Panchang and the existing daily mantra. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DailyRitualScreen(
    viewModel: SadhakViewModel,
    onBack: () -> Unit,
    homeViewModel: HomeViewModel = androidx.lifecycle.viewmodel.compose.viewModel(),
    panchangViewModel: PanchangViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
) {
    val context = LocalContext.current
    val isEng by viewModel.isEnglish.collectAsState()
    val tithi by panchangViewModel.currentTithi.collectAsState()
    val nakshatra by panchangViewModel.currentNakshatra.collectAsState()
    val sunrise by panchangViewModel.currentSunrise.collectAsState()
    val mantra by homeViewModel.dailyMantraItem.collectAsState()
    var step by remember { mutableIntStateOf(0) }
    var sankalpa by remember { mutableStateOf("") }
    var done by remember { mutableStateOf(false) }
    val total = 4

    fun t(en: String, hi: String) = if (isEng) en else hi

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text(t("Back", "वापस")) }
            Spacer(Modifier.weight(1f))
            Text(t("Daily Ritual", "दैनिक साधना"), fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.weight(1f))
            Spacer(Modifier.width(56.dp))
        }
        LinearProgressIndicator(progress = { if (done) 1f else step / total.toFloat() }, modifier = Modifier.fillMaxWidth())

        if (done) {
            Text(t("Your ritual is complete today. 🙏", "आज की आपकी साधना पूर्ण हुई। 🙏"), fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Text(t("It has been added to your Karma log.", "इसे आपके कर्म लॉग में जोड़ दिया गया है।"))
            Button(onClick = {
                com.example.utils.ShareCard.share(context, t("Morning ritual complete", "प्रातः साधना पूर्ण"), (if (isEng) mantra.nameEn else mantra.nameHi) + "\n" + tithi, "Jai Sanatan 🙏", t("Share", "साझा करें"))
            }, modifier = Modifier.fillMaxWidth()) { Text(t("Share card", "कार्ड साझा करें")) }
            OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) { Text(t("Done", "हो गया")) }
            return@Column
        }

        when (step) {
            0 -> {
                Text(t("1. Today at a glance", "1. आज का पंचांग"), fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(t("Tithi: ", "तिथि: ") + tithi.ifBlank { "…" })
                        Text(t("Nakshatra: ", "नक्षत्र: ") + nakshatra.ifBlank { "…" })
                        Text(t("Sunrise: ", "सूर्योदय: ") + sunrise.ifBlank { "…" })
                    }
                }
                Text(t("Take three slow breaths and settle in.", "तीन धीमी साँसें लें और शांत हो जाएँ।"), fontSize = 14.sp)
            }
            1 -> {
                Text(t("2. Today's mantra", "2. आज का मंत्र"), fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(if (isEng) mantra.nameEn else mantra.nameHi, fontWeight = FontWeight.Bold)
                        Text(mantra.sanskrit, fontSize = 18.sp)
                        Text(if (isEng) mantra.meaningEn else mantra.meaningHi, fontSize = 14.sp)
                    }
                }
            }
            2 -> {
                Text(t("3. Set your sankalpa", "3. आज का संकल्प"), fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                OutlinedTextField(value = sankalpa, onValueChange = { sankalpa = it }, modifier = Modifier.fillMaxWidth(),
                    label = { Text(t("My intention for today", "आज का मेरा संकल्प")) })
            }
            3 -> {
                Text(t("4. Japa", "4. जप"), fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                Text(t("Chant at least one round of your mala, then return here to finish.", "माला की कम से कम एक आवृत्ति जपें, फिर पूर्ण करने के लिए यहाँ लौटें।"))
                Button(onClick = { viewModel.navigateToBhakti("counter") }, modifier = Modifier.fillMaxWidth()) { Text(t("Open Japa Mala", "जप माला खोलें")) }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            if (step > 0) OutlinedButton(onClick = { step-- }, modifier = Modifier.weight(1f)) { Text(t("Previous", "पिछला")) }
            Button(onClick = {
                if (step == 2 && sankalpa.isNotBlank()) {
                    viewModel.addSankalpaLog(sankalpa.trim(), "", 0, SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date()))
                }
                if (step < total - 1) step++ else {
                    viewModel.logKarmaDeed("Completed daily ritual")
                    done = true
                }
            }, modifier = Modifier.weight(1f)) { Text(if (step < total - 1) t("Next", "आगे") else t("Complete", "पूर्ण करें")) }
        }
    }
}
