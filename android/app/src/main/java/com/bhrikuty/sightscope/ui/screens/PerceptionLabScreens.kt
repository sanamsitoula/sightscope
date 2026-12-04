package com.bhrikuty.sightscope.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.bhrikuty.sightscope.SightScopeApp
import com.bhrikuty.sightscope.core.testengine.ConfidenceLevel
import com.bhrikuty.sightscope.core.testengine.Staircase
import com.bhrikuty.sightscope.core.testengine.StaircaseConfig
import com.bhrikuty.sightscope.theme.SightColors
import com.bhrikuty.sightscope.theme.SightTypography
import com.bhrikuty.sightscope.ui.components.GradientHeroHeader
import com.bhrikuty.sightscope.ui.components.NonDiagnosticBanner
import com.bhrikuty.sightscope.ui.components.ResultSummaryPanel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.roundToInt
import kotlin.random.Random

private enum class LabStage { INTRO, ACTIVE, RESULT }

@Composable
fun DepthPerceptionScreen(onBack: () -> Unit) {
    val app = LocalContext.current.applicationContext as SightScopeApp
    val scope = rememberCoroutineScope()
    val strengths = remember { listOf(0.9f, 0.7f, 0.5f, 0.35f, 0.25f, 0.15f) }

    var stage by remember { mutableStateOf(LabStage.INTRO) }
    var idx by remember { mutableIntStateOf(0) }
    var nearIsLeft by remember { mutableStateOf(Random.nextBoolean()) }
    var correctCount by remember { mutableIntStateOf(0) }

    fun submit(choseLeft: Boolean) {
        if (choseLeft == nearIsLeft) correctCount++
        if (idx + 1 < strengths.size) {
            idx++
            nearIsLeft = Random.nextBoolean()
        } else {
            val pct = (correctCount * 100.0) / strengths.size
            scope.launch {
                app.repository.saveResult(
                    testId = "depth_perception",
                    title = "Depth Perception",
                    score = pct / 100.0,
                    formattedValue = "$correctCount / ${strengths.size}",
                    unit = "${pct.toInt()}% pictorial cue accuracy",
                    confidence = ConfidenceLevel.MEDIUM,
                    note = "Relative size & occlusion cues (not binocular stereo)"
                )
            }
            stage = LabStage.RESULT
        }
    }

    Scaffold(containerColor = SightColors.Canvas) { padding ->
        LazyColumn(modifier = Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(bottom = 28.dp)) {
            item { GradientHeroHeader("Depth Perception", "Pictorial size & occlusion depth cues.", onBack = onBack) }
            item {
                Column(modifier = Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    when (stage) {
                        LabStage.INTRO -> {
                            NonDiagnosticBanner("Note: Phone screens cannot show separate images to each eye. This screens monocular pictorial depth cues (size & occlusion), not binocular stereoacuity.")
                            Button(
                                onClick = { idx = 0; correctCount = 0; nearIsLeft = Random.nextBoolean(); stage = LabStage.ACTIVE },
                                modifier = Modifier.fillMaxWidth().height(54.dp),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = SightColors.DeepSage)
                            ) { Text("Start Depth Cue Check") }
                        }
                        LabStage.ACTIVE -> {
                            Text("TRIAL ${idx + 1} OF ${strengths.size} — WHICH SPHERE APPEARS CLOSER?", style = SightTypography.Overline, color = SightColors.DeepSage)
                            val delta = strengths[idx]
                            Canvas(modifier = Modifier.fillMaxWidth().height(210.dp).background(SightColors.WarmStone, RoundedCornerShape(16.dp))) {
                                val baseR = size.minDimension * 0.20f
                                val rLeft = if (nearIsLeft) baseR * (1f + delta * 0.35f) else baseR * (1f - delta * 0.25f)
                                val rRight = if (!nearIsLeft) baseR * (1f + delta * 0.35f) else baseR * (1f - delta * 0.25f)
                                val cLeft = Offset(size.width * 0.36f, size.height * 0.5f)
                                val cRight = Offset(size.width * 0.64f, size.height * 0.5f)
                                if (nearIsLeft) {
                                    drawCircle(SightColors.MutedText, radius = rRight, center = cRight)
                                    drawCircle(SightColors.DeepSage, radius = rLeft, center = cLeft)
                                } else {
                                    drawCircle(SightColors.MutedText, radius = rLeft, center = cLeft)
                                    drawCircle(SightColors.DeepSage, radius = rRight, center = cRight)
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                                Button(onClick = { submit(true) }, modifier = Modifier.weight(1f).height(52.dp), shape = RoundedCornerShape(14.dp)) { Text("Left is Closer") }
                                Button(onClick = { submit(false) }, modifier = Modifier.weight(1f).height(52.dp), shape = RoundedCornerShape(14.dp)) { Text("Right is Closer") }
                            }
                        }
                        LabStage.RESULT -> {
                            ResultSummaryPanel(
                                title = "Depth Perception",
                                metricValue = "$correctCount / ${strengths.size}",
                                metricUnit = "${(correctCount * 100) / strengths.size}% depth cues matched",
                                confidence = ConfidenceLevel.MEDIUM,
                                explanation = "Reflects judgment of monocular pictorial depth cues (relative size and overlap).",
                                limitations = "A flat 2D display cannot measure true binocular stereoacuity without polarized or dichoptic optics.",
                                onDone = onBack,
                                onRepeat = { idx = 0; correctCount = 0; stage = LabStage.ACTIVE }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PeripheralVisionScreen(onBack: () -> Unit) {
    val app = LocalContext.current.applicationContext as SightScopeApp
    val scope = rememberCoroutineScope()
    val sequence = remember { listOf("right", "up", "left", "down", "right", "left", null, "down", "up", null) }

    var stage by remember { mutableStateOf(LabStage.INTRO) }
    var idx by remember { mutableIntStateOf(0) }
    var flashQuadrant by remember { mutableStateOf<String?>(null) }
    var realCorrect by remember { mutableIntStateOf(0) }
    var falsePositives by remember { mutableIntStateOf(0) }

    LaunchedEffect(stage, idx) {
        if (stage == LabStage.ACTIVE) {
            flashQuadrant = null
            delay(Random.nextLong(700L, 1400L))
            val q = sequence[idx]
            if (q != null) {
                flashQuadrant = q
                delay(180L)
                flashQuadrant = null
            }
        }
    }

    fun answer(choice: String?) {
        val expected = sequence[idx]
        if (expected == null) {
            if (choice != null) falsePositives++
        } else if (choice == expected) {
            realCorrect++
        }
        if (idx + 1 < sequence.size) {
            idx++
        } else {
            val realCount = sequence.count { it != null }
            val acc = (realCorrect * 100.0) / realCount
            scope.launch {
                app.repository.saveResult(
                    testId = "peripheral_vision",
                    title = "Peripheral Awareness",
                    score = acc / 100.0,
                    formattedValue = "$realCorrect / $realCount",
                    unit = "${acc.toInt()}% ($falsePositives catch taps)",
                    confidence = if (falsePositives == 0) ConfidenceLevel.MEDIUM else ConfidenceLevel.LOW,
                    note = "Includes catch trials"
                )
            }
            stage = LabStage.RESULT
        }
    }

    Scaffold(containerColor = SightColors.Canvas) { padding ->
        LazyColumn(modifier = Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(bottom = 28.dp)) {
            item { GradientHeroHeader("Peripheral Awareness", "Noticing edge flashes while holding center gaze.", onBack = onBack) }
            item {
                Column(modifier = Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    when (stage) {
                        LabStage.INTRO -> {
                            NonDiagnosticBanner()
                            Text("Keep your eyes fixed on the center '+' dot. Tap which side briefly flashed, or 'No Flash' on blank catch trials.", style = SightTypography.Body, color = SightColors.Ink)
                            Button(
                                onClick = { idx = 0; realCorrect = 0; falsePositives = 0; stage = LabStage.ACTIVE },
                                modifier = Modifier.fillMaxWidth().height(54.dp),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = SightColors.DeepSage)
                            ) { Text("Start Peripheral Check") }
                        }
                        LabStage.ACTIVE -> {
                            Text("TRIAL ${idx + 1} OF ${sequence.size}", style = SightTypography.Overline, color = SightColors.DeepSage)
                            Canvas(modifier = Modifier.fillMaxWidth().height(230.dp).background(SightColors.DeepInk, RoundedCornerShape(16.dp))) {
                                val cx = size.width / 2f
                                val cy = size.height / 2f
                                drawLine(Color.White, Offset(cx - 14f, cy), Offset(cx + 14f, cy), strokeWidth = 4f)
                                drawLine(Color.White, Offset(cx, cy - 14f), Offset(cx, cy + 14f), strokeWidth = 4f)
                                val flashPos = when (flashQuadrant) {
                                    "left" -> Offset(28f, cy)
                                    "right" -> Offset(size.width - 28f, cy)
                                    "up" -> Offset(cx, 28f)
                                    "down" -> Offset(cx, size.height - 28f)
                                    else -> null
                                }
                                if (flashPos != null) {
                                    drawCircle(SightColors.Gold, radius = 16f, center = flashPos)
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                listOf("left" to "Left", "up" to "Top", "down" to "Bottom", "right" to "Right").forEach { (k, lbl) ->
                                    OutlinedButton(onClick = { answer(k) }, modifier = Modifier.weight(1f)) { Text(lbl, maxLines = 1) }
                                }
                            }
                            OutlinedButton(onClick = { answer(null) }, modifier = Modifier.fillMaxWidth()) { Text("No Flash Seen") }
                        }
                        LabStage.RESULT -> {
                            val realCount = sequence.count { it != null }
                            ResultSummaryPanel(
                                title = "Peripheral Awareness",
                                metricValue = "$realCorrect / $realCount",
                                metricUnit = "${(realCorrect * 100) / realCount}% detected ($falsePositives catch taps)",
                                confidence = if (falsePositives == 0) ConfidenceLevel.MEDIUM else ConfidenceLevel.LOW,
                                explanation = "Screens detection of brief flashes away from central fixation, with blank catch trials.",
                                limitations = "The phone cannot track eye gaze to verify central fixation; not a visual-field perimetry exam.",
                                onDone = onBack,
                                onRepeat = { idx = 0; realCorrect = 0; falsePositives = 0; stage = LabStage.ACTIVE }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun VisualAttentionScreen(onBack: () -> Unit) {
    val app = LocalContext.current.applicationContext as SightScopeApp
    val scope = rememberCoroutineScope()
    val setSizes = remember { listOf(4, 4, 8, 8, 12, 12) }

    var stage by remember { mutableStateOf(LabStage.INTRO) }
    var idx by remember { mutableIntStateOf(0) }
    var targetIndex by remember { mutableIntStateOf(0) }
    var startNs by remember { mutableLongStateOf(0L) }
    val rts = remember { mutableStateListOf<Long>() }
    var correctCount by remember { mutableIntStateOf(0) }

    fun nextTrial() {
        targetIndex = Random.nextInt(setSizes[idx])
        startNs = System.nanoTime()
    }

    fun pick(i: Int) {
        val ms = ((System.nanoTime() - startNs) / 1_000_000L).coerceAtLeast(1L)
        if (i == targetIndex) {
            correctCount++
            rts.add(ms)
        }
        if (idx + 1 < setSizes.size) {
            idx++
            nextTrial()
        } else {
            val meanMs = if (rts.isEmpty()) 0.0 else rts.average()
            scope.launch {
                app.repository.saveResult(
                    testId = "visual_attention",
                    title = "Visual Attention",
                    score = meanMs,
                    formattedValue = "${meanMs.toInt()}",
                    unit = "ms search ($correctCount/${setSizes.size} accurate)",
                    confidence = ConfidenceLevel.HIGH,
                    note = "4/8/12 item visual search"
                )
            }
            stage = LabStage.RESULT
        }
    }

    Scaffold(containerColor = SightColors.Canvas) { padding ->
        LazyColumn(modifier = Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(bottom = 28.dp)) {
            item { GradientHeroHeader("Visual Attention", "Odd-one-out visual search across distractor sets.", onBack = onBack) }
            item {
                Column(modifier = Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    when (stage) {
                        LabStage.INTRO -> {
                            NonDiagnosticBanner()
                            Text("Tap the orange circle among the blue circles as quickly and accurately as you can.", style = SightTypography.Body, color = SightColors.Ink)
                            Button(
                                onClick = { idx = 0; correctCount = 0; rts.clear(); nextTrial(); stage = LabStage.ACTIVE },
                                modifier = Modifier.fillMaxWidth().height(54.dp),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = SightColors.DeepSage)
                            ) { Text("Begin Visual Search") }
                        }
                        LabStage.ACTIVE -> {
                            val count = setSizes[idx]
                            Text("TRIAL ${idx + 1} OF ${setSizes.size} ($count ITEMS)", style = SightTypography.Overline, color = SightColors.DeepSage)
                            val cols = 4
                            val rows = (count + cols - 1) / cols
                            Column(verticalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
                                for (r in 0 until rows) {
                                    Row(horizontalArrangement = Arrangement.SpaceEvenly, modifier = Modifier.fillMaxWidth()) {
                                        for (c in 0 until cols) {
                                            val itemIdx = r * cols + c
                                            if (itemIdx < count) {
                                                val isTarget = itemIdx == targetIndex
                                                Box(
                                                    modifier = Modifier
                                                        .size(56.dp)
                                                        .background(
                                                            if (isTarget) Color(0xFFE0632E) else Color(0xFF3F6FBF),
                                                            RoundedCornerShape(28.dp)
                                                        )
                                                        .clickable { pick(itemIdx) }
                                                )
                                            } else {
                                                Spacer(Modifier.size(56.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        LabStage.RESULT -> {
                            val meanMs = if (rts.isEmpty()) 0 else rts.average().toInt()
                            ResultSummaryPanel(
                                title = "Visual Attention",
                                metricValue = "$meanMs",
                                metricUnit = "ms search ($correctCount/${setSizes.size} hits)",
                                confidence = ConfidenceLevel.HIGH,
                                explanation = "Measures visual search speed across increasing distractor counts (4, 8, and 12 items).",
                                limitations = "Measures single-feature color pop-out search rather than complex clinical attention.",
                                onDone = onBack,
                                onRepeat = { idx = 0; correctCount = 0; rts.clear(); nextTrial(); stage = LabStage.ACTIVE }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun VisualMemoryScreen(onBack: () -> Unit) {
    val app = LocalContext.current.applicationContext as SightScopeApp
    val scope = rememberCoroutineScope()
    val palette = remember {
        listOf(Color(0xFFE0632E), Color(0xFF3F6FBF), Color(0xFF4CAF50), Color(0xFFEFC94C), Color(0xFF9C6ADE), Color(0xFF35C2C1))
    }
    val trialSpecs = remember { listOf(3 to false, 3 to true, 4 to false, 4 to true, 5 to false, 5 to true) }

    var stage by remember { mutableStateOf(LabStage.INTRO) }
    var idx by remember { mutableIntStateOf(0) }
    var phase by remember { mutableStateOf("study") } // study -> delay -> probe
    var studyColors by remember { mutableStateOf(listOf<Color>()) }
    var probeColors by remember { mutableStateOf(listOf<Color>()) }
    var hits by remember { mutableIntStateOf(0) }
    var correctRejects by remember { mutableIntStateOf(0) }

    fun prepareTrial(i: Int) {
        val (size, changed) = trialSpecs[i]
        val base = List(size) { palette[Random.nextInt(palette.size)] }
        studyColors = base
        probeColors = if (changed) {
            val changePos = Random.nextInt(size)
            val alt = palette.filter { it != base[changePos] }.random()
            base.mapIndexed { k, c -> if (k == changePos) alt else c }
        } else base
        phase = "study"
    }

    LaunchedEffect(stage, idx, phase) {
        if (stage == LabStage.ACTIVE) {
            if (phase == "study") {
                delay(1200L)
                phase = "delay"
            } else if (phase == "delay") {
                delay(700L)
                phase = "probe"
            }
        }
    }

    fun submit(userSaidChanged: Boolean) {
        val actuallyChanged = trialSpecs[idx].second
        if (actuallyChanged && userSaidChanged) hits++
        if (!actuallyChanged && !userSaidChanged) correctRejects++

        if (idx + 1 < trialSpecs.size) {
            idx++
            prepareTrial(idx)
        } else {
            val totalCorrect = hits + correctRejects
            val cowanK = ((hits / 3.0) + (correctRejects / 3.0) - 1.0).coerceAtLeast(0.0) * 4.0
            scope.launch {
                app.repository.saveResult(
                    testId = "visual_memory",
                    title = "Visual Memory",
                    score = cowanK,
                    formattedValue = String.format(Locale.US, "%.1f", cowanK),
                    unit = "approx. Cowan's K ($totalCorrect/${trialSpecs.size} matched)",
                    confidence = ConfidenceLevel.MEDIUM,
                    note = "Change-detection working memory across 3–5 items"
                )
            }
            stage = LabStage.RESULT
        }
    }

    Scaffold(containerColor = SightColors.Canvas) { padding ->
        LazyColumn(modifier = Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(bottom = 28.dp)) {
            item { GradientHeroHeader("Visual Memory", "Short-term visual change detection.", onBack = onBack) }
            item {
                Column(modifier = Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    when (stage) {
                        LabStage.INTRO -> {
                            NonDiagnosticBanner()
                            Text("Memorize the colored squares briefly shown, then judge whether one color changed after the pause.", style = SightTypography.Body, color = SightColors.Ink)
                            Button(
                                onClick = { idx = 0; hits = 0; correctRejects = 0; prepareTrial(0); stage = LabStage.ACTIVE },
                                modifier = Modifier.fillMaxWidth().height(54.dp),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = SightColors.DeepSage)
                            ) { Text("Start Memory Check") }
                        }
                        LabStage.ACTIVE -> {
                            Text("TRIAL ${idx + 1} OF ${trialSpecs.size} — ${phase.uppercase()}", style = SightTypography.Overline, color = SightColors.DeepSage)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(210.dp)
                                    .background(SightColors.WarmStone, RoundedCornerShape(16.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                when (phase) {
                                    "study" -> Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                        studyColors.forEach { c -> Box(Modifier.size(48.dp).background(c, RoundedCornerShape(10.dp))) }
                                    }
                                    "delay" -> Text("Remember...", style = SightTypography.CardTitle, color = SightColors.MutedText)
                                    else -> Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                        probeColors.forEach { c -> Box(Modifier.size(48.dp).background(c, RoundedCornerShape(10.dp))) }
                                    }
                                }
                            }
                            if (phase == "probe") {
                                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                                    OutlinedButton(onClick = { submit(false) }, modifier = Modifier.weight(1f).height(52.dp)) { Text("Same") }
                                    Button(onClick = { submit(true) }, modifier = Modifier.weight(1f).height(52.dp)) { Text("Changed") }
                                }
                            }
                        }
                        LabStage.RESULT -> {
                            val totalCorrect = hits + correctRejects
                            val cowanK = ((hits / 3.0) + (correctRejects / 3.0) - 1.0).coerceAtLeast(0.0) * 4.0
                            ResultSummaryPanel(
                                title = "Visual Memory",
                                metricValue = String.format(Locale.US, "%.1f", cowanK),
                                metricUnit = "approx. Cowan's K ($totalCorrect/${trialSpecs.size} correct)",
                                confidence = ConfidenceLevel.MEDIUM,
                                explanation = "Estimates visual working-memory capacity across 3, 4, and 5 colored squares.",
                                limitations = "Small trial count makes individual K estimates noisy; track trends across multiple sessions.",
                                onDone = onBack,
                                onRepeat = { idx = 0; hits = 0; correctRejects = 0; prepareTrial(0); stage = LabStage.ACTIVE }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MotionPerceptionScreen(onBack: () -> Unit) {
    val app = LocalContext.current.applicationContext as SightScopeApp
    val scope = rememberCoroutineScope()

    var stage by remember { mutableStateOf(LabStage.INTRO) }
    var staircase by remember {
        mutableStateOf(Staircase(StaircaseConfig(startLevel = 0.6, stepSize = 0.1, minLevel = 0.05, maxLevel = 1.0, reversalsToTerminate = 4, maxTrials = 10)))
    }
    var directionRight by remember { mutableStateOf(Random.nextBoolean()) }
    var phaseT by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(stage) {
        while (stage == LabStage.ACTIVE) {
            phaseT = (phaseT + 0.025f) % 1f
            delay(16L)
        }
    }

    fun answer(choseRight: Boolean) {
        staircase.recordResponse(choseRight == directionRight)
        if (staircase.isDone) {
            val thresh = staircase.threshold
            scope.launch {
                app.repository.saveResult(
                    testId = "motion_perception",
                    title = "Motion Perception",
                    score = thresh,
                    formattedValue = "${(thresh * 100).roundToInt()}%",
                    unit = "coherence threshold",
                    confidence = ConfidenceLevel.MEDIUM,
                    note = "Random-dot kinematogram"
                )
            }
            stage = LabStage.RESULT
        } else {
            directionRight = Random.nextBoolean()
        }
    }

    Scaffold(containerColor = SightColors.Canvas) { padding ->
        LazyColumn(modifier = Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(bottom = 28.dp)) {
            item { GradientHeroHeader("Motion Perception", "Coherent random-dot motion direction.", onBack = onBack) }
            item {
                Column(modifier = Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    when (stage) {
                        LabStage.INTRO -> {
                            NonDiagnosticBanner("Advisory: This module displays continuously moving dots. Skip if you experience motion sensitivity.")
                            Button(
                                onClick = {
                                    staircase = Staircase(StaircaseConfig(startLevel = 0.6, stepSize = 0.1, minLevel = 0.05, maxLevel = 1.0, reversalsToTerminate = 4, maxTrials = 10))
                                    directionRight = Random.nextBoolean()
                                    stage = LabStage.ACTIVE
                                },
                                modifier = Modifier.fillMaxWidth().height(54.dp),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = SightColors.DeepSage)
                            ) { Text("Start Motion Check") }
                        }
                        LabStage.ACTIVE -> {
                            Text("TRIAL ${staircase.trialCount + 1} — COHERENCE ${(staircase.level * 100).roundToInt()}%", style = SightTypography.Overline, color = SightColors.DeepSage)
                            Canvas(modifier = Modifier.fillMaxWidth().height(220.dp).background(SightColors.DeepInk, RoundedCornerShape(16.dp))) {
                                val rnd = java.util.Random(42L)
                                val dotCount = 90
                                val coh = staircase.level.toFloat()
                                val dirSign = if (directionRight) 1f else -1f
                                for (i in 0 until dotCount) {
                                    val baseX = rnd.nextFloat()
                                    val baseY = rnd.nextFloat() * size.height
                                    val isSignal = i < (dotCount * coh).toInt()
                                    val xNorm = if (isSignal) {
                                        ((baseX + dirSign * phaseT) % 1f + 1f) % 1f
                                    } else {
                                        val rAngle = rnd.nextFloat() * 2f - 1f
                                        ((baseX + rAngle * phaseT) % 1f + 1f) % 1f
                                    }
                                    drawCircle(Color.White, radius = 4.5f, center = Offset(xNorm * size.width, baseY))
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                                Button(onClick = { answer(false) }, modifier = Modifier.weight(1f).height(52.dp)) { Text("Moving Left") }
                                Button(onClick = { answer(true) }, modifier = Modifier.weight(1f).height(52.dp)) { Text("Moving Right") }
                            }
                        }
                        LabStage.RESULT -> {
                            val thresh = staircase.threshold
                            ResultSummaryPanel(
                                title = "Motion Perception",
                                metricValue = "${(thresh * 100).roundToInt()}%",
                                metricUnit = "motion coherence threshold",
                                confidence = ConfidenceLevel.MEDIUM,
                                explanation = "Lower percentages mean detecting coherent directional motion even when most dots move randomly.",
                                limitations = "Phone screen frame drops or motion blur can raise apparent coherence thresholds.",
                                onDone = onBack,
                                onRepeat = { stage = LabStage.INTRO }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EyeFatigueScreen(onBack: () -> Unit) {
    val app = LocalContext.current.applicationContext as SightScopeApp
    val scope = rememberCoroutineScope()
    val questions = remember {
        listOf(
            "How often have your eyes felt strained after screen use?",
            "How often have your eyes felt dry or irritated?",
            "How often has your vision felt temporarily blurred after screen use?",
            "How often have you had headaches associated with screen use?",
            "How often have you had difficulty refocusing after extended screen use?"
        )
    }

    var stage by remember { mutableStateOf(LabStage.INTRO) }
    var qIdx by remember { mutableIntStateOf(0) }
    val ratings = remember { mutableStateListOf<Int>() }

    fun rate(score: Int) {
        ratings.add(score)
        if (qIdx + 1 < questions.size) {
            qIdx++
        } else {
            val mean = ratings.average()
            scope.launch {
                app.repository.saveResult(
                    testId = "eye_fatigue",
                    title = "Eye Fatigue Survey",
                    score = mean,
                    formattedValue = String.format(Locale.US, "%.1f / 5", mean),
                    unit = "mean comfort rating",
                    confidence = ConfidenceLevel.MEDIUM,
                    note = "Original 5-item self-report survey"
                )
            }
            stage = LabStage.RESULT
        }
    }

    Scaffold(containerColor = SightColors.Canvas) { padding ->
        LazyColumn(modifier = Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(bottom = 28.dp)) {
            item { GradientHeroHeader("Eye Fatigue Survey", "Self-report of recent digital eye strain.", onBack = onBack) }
            item {
                Column(modifier = Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    when (stage) {
                        LabStage.INTRO -> {
                            NonDiagnosticBanner()
                            Text("Rate 5 short items from 1 (Never) to 5 (Very often). This is a personal comfort log, not a validated clinical scale.", style = SightTypography.Body, color = SightColors.Ink)
                            Button(
                                onClick = { qIdx = 0; ratings.clear(); stage = LabStage.ACTIVE },
                                modifier = Modifier.fillMaxWidth().height(54.dp),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = SightColors.DeepSage)
                            ) { Text("Start 5-Item Survey") }
                        }
                        LabStage.ACTIVE -> {
                            Text("QUESTION ${qIdx + 1} OF ${questions.size}", style = SightTypography.Overline, color = SightColors.DeepSage)
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = SightColors.Surface),
                                border = BorderStroke(1.dp, SightColors.Border),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(questions[qIdx], style = SightTypography.SectionTitle, color = SightColors.Ink, modifier = Modifier.padding(20.dp))
                            }
                            val labels = listOf(1 to "Never", 2 to "Rarely", 3 to "Sometimes", 4 to "Often", 5 to "Very often")
                            labels.forEach { (valInt, lbl) ->
                                OutlinedButton(
                                    onClick = { rate(valInt) },
                                    modifier = Modifier.fillMaxWidth().height(48.dp),
                                    shape = RoundedCornerShape(12.dp)
                                ) { Text("$valInt — $lbl") }
                            }
                        }
                        LabStage.RESULT -> {
                            val mean = if (ratings.isEmpty()) 0.0 else ratings.average()
                            ResultSummaryPanel(
                                title = "Eye Fatigue Survey",
                                metricValue = String.format(Locale.US, "%.1f / 5", mean),
                                metricUnit = "self-reported strain rating",
                                confidence = ConfidenceLevel.MEDIUM,
                                explanation = "Lower ratings reflect fewer screen-related strain symptoms. Try the 20-20-20 Eye Wellness timer if comfort drops.",
                                limitations = "Subjective self-report for personal reflection only; not a validated clinical symptom score.",
                                onDone = onBack,
                                onRepeat = { qIdx = 0; ratings.clear(); stage = LabStage.ACTIVE }
                            )
                        }
                    }
                }
            }
        }
    }
}
