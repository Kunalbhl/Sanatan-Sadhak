package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ConnectivityMonitor
import kotlinx.coroutines.delay

/** A thin strip shown only after the phone has been offline for a couple of seconds. */
@Composable
fun OfflineBanner(isEng: Boolean, modifier: Modifier = Modifier) {
    val online by ConnectivityMonitor.online.collectAsState()
    var show by remember { mutableStateOf(false) }
    LaunchedEffect(online) {
        if (online) show = false else { delay(2500); show = true }
    }
    AnimatedVisibility(visible = show, modifier = modifier) {
        Box(
            modifier = Modifier.fillMaxWidth().background(Color(0xFF5D4037)).padding(horizontal = 12.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (isEng) "Offline. Panchang, Japa, bell and your saved items still work."
                else "ऑफ़लाइन। पंचांग, जप, घंटी और आपकी सहेजी सामग्री चलती रहेगी।",
                color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center
            )
        }
    }
}
