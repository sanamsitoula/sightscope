package com.bhrikuty.sightscope.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.bhrikuty.sightscope.SightScopeApp
import com.bhrikuty.sightscope.core.testengine.TrendCalculator
import com.bhrikuty.sightscope.data.EyeWellnessNotifier
import com.bhrikuty.sightscope.theme.SightColors
import com.bhrikuty.sightscope.theme.SightTypography
import com.bhrikuty.sightscope.ui.components.GradientHeroHeader
import com.bhrikuty.sightscope.ui.components.NonDiagnosticBanner
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date

@Composable
fun HistoryScreen(onBack: () -> Unit) {
    val app = LocalContext.current.applicationContext as SightScopeApp
    val scope = rememberCoroutineScope()
    val history by app.repository.observeHistory().collectAsState(initial = emptyList())
    var confirmClear by remember { mutableStateOf(false) }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("Clear all local history?") },
            text = { Text("This deletes every saved test session on this device. This cannot be undone.") },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch { app.repository.clearAll() }
                    confirmClear = false
                }) { Text("Delete All", color = SightColors.Error) }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) { Text("Cancel") }
            }
        )
    }

    Scaffold(containerColor = SightColors.Canvas) { padding ->
        LazyColumn(modifier = Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(bottom = 28.dp)) {
            item { GradientHeroHeader("Session History", "Stored locally on this device.", onBack = onBack) }
            if (history.isEmpty()) {
                item {
                    Column(modifier = Modifier.padding(24.dp)) {
                        Text("No sessions recorded yet. Run any screening test from the dashboard to log your first result.", style = SightTypography.Body, color = SightColors.MutedText)
                    }
                }
            } else {
                item {
                    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = { confirmClear = true }) {
                            Text("Clear History", color = SightColors.Error)
                        }
                    }
                }
                items(history) { item ->
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = SightColors.Surface),
                        border = BorderStroke(1.dp, SightColors.Border),
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp)
                    ) {
                        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.title, style = SightTypography.CardTitle, color = SightColors.Ink)
                                Text(
                                    DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(item.timestampMs)),
                                    style = SightTypography.Secondary,
                                    color = SightColors.MutedText
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(item.formattedValue, style = SightTypography.SectionTitle, color = SightColors.DeepSage)
                                Text(item.unit, style = SightTypography.Secondary, color = SightColors.MutedText)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TrendsScreen(onBack: () -> Unit) {
    val app = LocalContext.current.applicationContext as SightScopeApp
    val history by app.repository.observeHistory().collectAsState(initial = emptyList())
    val grouped = remember(history) { history.groupBy { it.testId } }
    val summaries = remember(grouped) { grouped.mapNotNull { (id, list) -> TrendCalculator.summarize(id, list) } }

    Scaffold(containerColor = SightColors.Canvas) { padding ->
        LazyColumn(modifier = Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(bottom = 28.dp)) {
            item { GradientHeroHeader("Personal Trends", "Each dimension tracked independently — never combined.", onBack = onBack) }
            item {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    NonDiagnosticBanner("Trends compare your earliest session to your latest session in neutral terms. Conditions like lighting and distance can shift scores.")
                    if (summaries.isEmpty()) {
                        Text("Complete at least one test to begin seeing personal trends.", style = SightTypography.Body, color = SightColors.MutedText)
                    } else {
                        summaries.forEach { t ->
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = SightColors.Surface),
                                border = BorderStroke(1.dp, SightColors.Border),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(t.title, style = SightTypography.CardTitle, color = SightColors.Ink)
                                    Text("Baseline: ${t.baseline.formattedValue} -> Current: ${t.current.formattedValue} (${t.sampleCount} runs)", style = SightTypography.Body, color = SightColors.Ink)
                                    Text(t.direction.label.uppercase(), style = SightTypography.Overline, color = SightColors.DeepSage)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ProfileScreen(onBack: () -> Unit) {
    val app = LocalContext.current.applicationContext as SightScopeApp
    val history by app.repository.observeHistory().collectAsState(initial = emptyList())
    val latestByTest = remember(history) { history.groupBy { it.testId }.mapValues { it.value.first() }.values.toList() }

    Scaffold(containerColor = SightColors.Canvas) { padding ->
        LazyColumn(modifier = Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(bottom = 28.dp)) {
            item { GradientHeroHeader("Vision Profile", "Separate dimensions — never one combined score.", onBack = onBack) }
            item {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (latestByTest.isEmpty()) {
                        Text("No test dimensions recorded yet.", style = SightTypography.Body, color = SightColors.MutedText)
                    } else {
                        latestByTest.forEach { r ->
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = SightColors.Surface),
                                border = BorderStroke(1.dp, SightColors.Border),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(r.title, style = SightTypography.CardTitle, color = SightColors.Ink)
                                        Text(r.confidence.label, style = SightTypography.Secondary, color = SightColors.MutedText)
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(r.formattedValue, style = SightTypography.SectionTitle, color = SightColors.Ink)
                                        Text(r.unit, style = SightTypography.Secondary, color = SightColors.DeepSage)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EducationScreen(onBack: () -> Unit) {
    val topics = listOf(
        "Acuity & 5-Arcminute Optotypes" to "Standard Tumbling E and Landolt C letters measure the smallest gap (1/5 of total height) your eyes resolve at a calibrated distance.",
        "Contrast vs Sharpness" to "High-contrast letters test sharp focus; contrast sensitivity explores how well you spot subtle gray differences in real-world low light.",
        "Color & Cone Receptors" to "Procedural dot plates vary hue separation along red-green confusion axes while keeping dot sizes random so luminance cues stay hidden.",
        "Eyes Collect Light; Brain Builds the World" to "Visual attention, working memory, reaction speed, and coherent motion reflect how cortical pathways interpret retinal signals."
    )

    Scaffold(containerColor = SightColors.Canvas) { padding ->
        LazyColumn(modifier = Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(bottom = 28.dp)) {
            item { GradientHeroHeader("Eye & Brain Lab", "How vision science works behind each screen.", onBack = onBack) }
            item {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    topics.forEach { (title, body) ->
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = SightColors.Surface),
                            border = BorderStroke(1.dp, SightColors.Border),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(title, style = SightTypography.CardTitle, color = SightColors.Ink)
                                Text(body, style = SightTypography.Body, color = SightColors.MutedText)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PrivacyScreen(onBack: () -> Unit) {
    Scaffold(containerColor = SightColors.Canvas) { padding ->
        LazyColumn(modifier = Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(bottom = 28.dp)) {
            item { GradientHeroHeader("Privacy & Data", "100% offline. Your results stay on this phone.", onBack = onBack) }
            item {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = SightColors.Surface),
                        border = BorderStroke(1.dp, SightColors.Border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("LOCAL STORAGE ONLY", style = SightTypography.Overline, color = SightColors.DeepSage)
                            Text("• All test sessions and calibration settings are stored locally in an on-device SQLite Room database and Android SharedPreferences.", style = SightTypography.Body, color = SightColors.Ink)
                            Text("• Zero accounts, zero cloud uploads, zero ad SDKs, and zero third-party analytics.", style = SightTypography.Body, color = SightColors.Ink)
                            Text("• Only optional local notification permission (POST_NOTIFICATIONS) is requested if you turn on 20-20-20 eye break reminders.", style = SightTypography.Body, color = SightColors.Ink)
                        }
                    }
                    NonDiagnosticBanner()
                }
            }
        }
    }
}

@Composable
fun EyeWellnessScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val app = context.applicationContext as SightScopeApp
    var reminderOn by remember { mutableStateOf(app.prefs.reminderEnabled) }
    var resetRunning by remember { mutableStateOf(false) }
    var secondsLeft by remember { mutableIntStateOf(60) }

    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        reminderOn = granted
        app.prefs.reminderEnabled = granted
    }

    LaunchedEffect(resetRunning) {
        while (resetRunning && secondsLeft > 0) {
            delay(1000L)
            secondsLeft--
        }
        if (secondsLeft == 0) {
            resetRunning = false
        }
    }

    Scaffold(containerColor = SightColors.Canvas) { padding ->
        LazyColumn(modifier = Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(bottom = 28.dp)) {
            item { GradientHeroHeader("Eye Wellness", "20-20-20 breaks & a one-minute focus reset.", onBack = onBack) }
            item {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = SightColors.Surface),
                        border = BorderStroke(1.dp, SightColors.Border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("20-20-20 Break Reminders", style = SightTypography.CardTitle, color = SightColors.Ink)
                                Text("Look 20 ft (6 m) away for 20 sec every 20 min.", style = SightTypography.Secondary, color = SightColors.MutedText)
                            }
                            Switch(
                                checked = reminderOn,
                                onCheckedChange = { checked ->
                                    if (checked && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        val ok = ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
                                        if (!ok) {
                                            notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                            return@Switch
                                        }
                                    }
                                    reminderOn = checked
                                    app.prefs.reminderEnabled = checked
                                }
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = { EyeWellnessNotifier.sendBreakReminder(context) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    ) { Text("Send Test Break Reminder") }

                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = SightColors.SoftSage),
                        border = BorderStroke(1.dp, SightColors.Border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("ONE-MINUTE EYE RESET", style = SightTypography.Overline, color = SightColors.DeepSage)
                            Spacer(Modifier.height(8.dp))
                            Text("${secondsLeft}s", style = SightTypography.Metric, color = SightColors.Ink)
                            Spacer(Modifier.height(8.dp))
                            Text(
                                when {
                                    secondsLeft > 40 -> "Step 1: Look across the room or out a window (20 ft away)."
                                    secondsLeft > 20 -> "Step 2: Gently blink slowly 10 times to refresh tear film."
                                    secondsLeft > 0 -> "Step 3: Relax shoulders and let eyes rest unfocussed."
                                    else -> "Reset complete."
                                },
                                style = SightTypography.Body,
                                color = SightColors.Ink
                            )
                            Spacer(Modifier.height(14.dp))
                            Button(
                                onClick = {
                                    if (!resetRunning) {
                                        if (secondsLeft == 0) secondsLeft = 60
                                        resetRunning = true
                                    } else {
                                        resetRunning = false
                                    }
                                },
                                modifier = Modifier.fillMaxWidth().height(50.dp),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = SightColors.DeepSage)
                            ) {
                                Text(if (resetRunning) "Pause Reset" else if (secondsLeft == 0) "Restart 60s Reset" else "Start 60s Reset")
                            }
                        }
                    }
                }
            }
        }
    }
}
