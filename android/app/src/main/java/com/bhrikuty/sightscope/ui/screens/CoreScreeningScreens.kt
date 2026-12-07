package com.bhrikuty.sightscope.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.bhrikuty.sightscope.SightScopeApp
import com.bhrikuty.sightscope.core.scientific.OptotypeSizing
import com.bhrikuty.sightscope.core.testengine.ConfidenceLevel
import com.bhrikuty.sightscope.core.testengine.Staircase
import com.bhrikuty.sightscope.core.testengine.StaircaseConfig
import com.bhrikuty.sightscope.theme.SightColors
import com.bhrikuty.sightscope.theme.SightTypography
import com.bhrikuty.sightscope.ui.components.ColorPlateCanvas
import com.bhrikuty.sightscope.ui.components.ColorPlateShape
import com.bhrikuty.sightscope.ui.components.FocusTargetCanvas
import com.bhrikuty.sightscope.ui.components.GradientHeroHeader
import com.bhrikuty.sightscope.ui.components.NonDiagnosticBanner
import com.bhrikuty.sightscope.ui.components.OptotypeCanvas
import com.bhrikuty.sightscope.ui.components.OptotypeShape
import com.bhrikuty.sightscope.ui.components.OrientationResponsePad
import com.bhrikuty.sightscope.ui.components.ResultSummaryPanel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.abs
import kotlin.math.log10
import kotlin.random.Random

private enum class SessionStage { INTRO, PRACTICE, MAIN, RESULT }

@Composable
fun AcuityFlowScreen(isNearVision: Boolean, onBack: () -> Unit) {
    val context = LocalContext.current
    val app = context.applicationContext as SightScopeApp
    val scope = rememberCoroutineScope()
    val ppi = app.prefs.effectivePpi(context.resources.displayMetrics)
    val distanceMm = if (isNearVision) 400.0 else 2000.0
    val minLogMar = maxOf(-0.3, OptotypeSizing.minRepresentableLogMar(distanceMm, ppi))
    val testId = if (isNearVision) "near_vision" else "visual_acuity"
    val title = if (isNearVision) "Near Vision & Reading" else "Visual Acuity"
    val distanceLabel = if (isNearVision) "40 cm (comfortable reading distance)" else "2 meters (arms-length+ distance)"

    var stage by remember { mutableStateOf(SessionStage.INTRO) }
    var staircase by remember {
        mutableStateOf(
            Staircase(StaircaseConfig(startLevel = 0.6, stepSize = 0.1, minLevel = minLogMar, maxLevel = 1.0, reversalsToTerminate = 2, maxTrials = 4))
        )
    }
    var orientation by remember { mutableIntStateOf(0) }
    var shape by remember { mutableStateOf(OptotypeShape.TUMBLING_E) }
    var finalLogMar by remember { mutableStateOf(0.0) }

    fun nextStimulus() {
        val dirs = listOf(0, 90, 180, 270)
        orientation = dirs[Random.nextInt(dirs.size)]
        shape = if (Random.nextBoolean()) OptotypeShape.TUMBLING_E else OptotypeShape.LANDOLT_C
    }

    fun startPractice() {
        staircase = Staircase(StaircaseConfig(startLevel = 0.6, stepSize = 0.1, minLevel = minLogMar, maxLevel = 1.0, reversalsToTerminate = 2, maxTrials = 3))
        nextStimulus()
        stage = SessionStage.PRACTICE
    }

    fun startMain() {
        staircase = Staircase(StaircaseConfig(startLevel = 0.5, stepSize = 0.1, minLevel = minLogMar, maxLevel = 1.0, reversalsToTerminate = 4, maxTrials = 12))
        nextStimulus()
        stage = SessionStage.MAIN
    }

    fun handleAnswer(chosenDeg: Int) {
        val correct = chosenDeg == orientation
        staircase.recordResponse(correct)
        if (staircase.isDone) {
            if (stage == SessionStage.PRACTICE) {
                startMain()
            } else {
                finalLogMar = staircase.threshold
                val formatted = String.format(Locale.US, "%.2f", finalLogMar)
                val snellen = OptotypeSizing.formatSnellenApprox(finalLogMar)
                val conf = if (app.prefs.isCalibrated) ConfidenceLevel.HIGH else ConfidenceLevel.MEDIUM
                scope.launch {
                    app.repository.saveResult(
                        testId = testId,
                        title = title,
                        score = finalLogMar,
                        formattedValue = formatted,
                        unit = "logMAR ($snellen equiv.)",
                        confidence = conf,
                        note = "Viewing distance $distanceLabel"
                    )
                }
                stage = SessionStage.RESULT
            }
        } else {
            nextStimulus()
        }
    }

    Scaffold(containerColor = SightColors.Canvas) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(bottom = 28.dp)
        ) {
            item {
                GradientHeroHeader(
                    title = title,
                    subtitle = "5-arcminute optotype staircase at $distanceLabel.",
                    onBack = onBack
                )
            }
            item {
                Column(
                    modifier = Modifier.padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    when (stage) {
                        SessionStage.INTRO -> {
                            NonDiagnosticBanner()
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = SightColors.Surface),
                                border = BorderStroke(1.dp, SightColors.Border),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("INSTRUCTIONS", style = SightTypography.Overline, color = SightColors.MutedText)
                                    Text(
                                        "Hold the phone at $distanceLabel in even indoor light. Tap the direction the E's arms or C's gap points. You will complete 3 quick practice rounds first.",
                                        style = SightTypography.Body,
                                        color = SightColors.Ink
                                    )
                                }
                            }
                            Button(
                                onClick = { startPractice() },
                                modifier = Modifier.fillMaxWidth().height(54.dp),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = SightColors.DeepSage)
                            ) {
                                Text("Start Practice")
                            }
                        }

                        SessionStage.PRACTICE, SessionStage.MAIN -> {
                            val label = if (stage == SessionStage.PRACTICE) "PRACTICE" else "TRIAL ${staircase.trialCount + 1}"
                            Text(label, style = SightTypography.Overline, color = SightColors.DeepSage)
                            val geom = OptotypeSizing.geometry(
                                logMAR = staircase.level,
                                viewingDistanceMm = distanceMm,
                                ppi = ppi
                            )
                            OptotypeCanvas(
                                shape = shape,
                                heightPx = geom.heightPx.toFloat(),
                                strokePx = geom.strokePx.toFloat(),
                                orientationDeg = orientation
                            )
                            OrientationResponsePad(onAnswerDeg = ::handleAnswer)
                        }

                        SessionStage.RESULT -> {
                            val snellen = OptotypeSizing.formatSnellenApprox(finalLogMar)
                            ResultSummaryPanel(
                                title = title,
                                metricValue = String.format(Locale.US, "%.2f", finalLogMar),
                                metricUnit = "logMAR ($snellen approx.)",
                                confidence = if (app.prefs.isCalibrated) ConfidenceLevel.HIGH else ConfidenceLevel.MEDIUM,
                                explanation = "Lower logMAR values correspond to resolving smaller optotype gaps (0.00 logMAR ≈ 20/20).",
                                limitations = "Screen brightness, reflections, and exact viewing distance affect optotype thresholds. Not a clinical refraction.",
                                onDone = onBack,
                                onRepeat = { stage = SessionStage.INTRO }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ContrastScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val app = context.applicationContext as SightScopeApp
    val scope = rememberCoroutineScope()
    val ppi = app.prefs.effectivePpi(context.resources.displayMetrics)

    var stage by remember { mutableStateOf(SessionStage.INTRO) }
    var staircase by remember {
        mutableStateOf(Staircase(StaircaseConfig(startLevel = 0.6, stepSize = 0.1, minLevel = 0.03, maxLevel = 1.0, reversalsToTerminate = 4, maxTrials = 12)))
    }
    var orientation by remember { mutableIntStateOf(0) }
    var thresholdContrast by remember { mutableStateOf(0.1) }

    fun nextStimulus() {
        orientation = listOf(0, 90, 180, 270)[Random.nextInt(4)]
    }

    fun startMain() {
        staircase = Staircase(StaircaseConfig(startLevel = 0.6, stepSize = 0.1, minLevel = 0.03, maxLevel = 1.0, reversalsToTerminate = 4, maxTrials = 12))
        nextStimulus()
        stage = SessionStage.MAIN
    }

    fun handleAnswer(chosen: Int) {
        staircase.recordResponse(chosen == orientation)
        if (staircase.isDone) {
            thresholdContrast = staircase.threshold.coerceIn(0.03, 1.0)
            val logCs = -log10(thresholdContrast)
            scope.launch {
                app.repository.saveResult(
                    testId = "contrast_sensitivity",
                    title = "Contrast Sensitivity",
                    score = logCs,
                    formattedValue = String.format(Locale.US, "%.2f", logCs),
                    unit = "logCS (${(thresholdContrast * 100).toInt()}% contrast)",
                    confidence = if (app.prefs.isCalibrated) ConfidenceLevel.HIGH else ConfidenceLevel.MEDIUM,
                    note = "Fixed 0.3 logMAR optotype"
                )
            }
            stage = SessionStage.RESULT
        } else {
            nextStimulus()
        }
    }

    Scaffold(containerColor = SightColors.Canvas) { padding ->
        LazyColumn(modifier = Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(bottom = 28.dp)) {
            item {
                GradientHeroHeader("Contrast Sensitivity", "Detecting faint shapes on a bright background.", onBack = onBack)
            }
            item {
                Column(modifier = Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    when (stage) {
                        SessionStage.INTRO -> {
                            NonDiagnosticBanner()
                            Text("Keep screen brightness comfortable and steady. Tap the open direction of the faint E as contrast decreases.", style = SightTypography.Body, color = SightColors.Ink)
                            Button(
                                onClick = { startMain() },
                                modifier = Modifier.fillMaxWidth().height(54.dp),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = SightColors.DeepSage)
                            ) { Text("Begin Contrast Test") }
                        }
                        SessionStage.PRACTICE, SessionStage.MAIN -> {
                            Text("TRIAL ${staircase.trialCount + 1}", style = SightTypography.Overline, color = SightColors.DeepSage)
                            val geom = OptotypeSizing.geometry(logMAR = 0.3, viewingDistanceMm = 600.0, ppi = ppi)
                            OptotypeCanvas(
                                shape = OptotypeShape.TUMBLING_E,
                                heightPx = geom.heightPx.toFloat(),
                                strokePx = geom.strokePx.toFloat(),
                                orientationDeg = orientation,
                                contrast = staircase.level.toFloat()
                            )
                            OrientationResponsePad(onAnswerDeg = ::handleAnswer)
                        }
                        SessionStage.RESULT -> {
                            val logCs = -log10(thresholdContrast)
                            ResultSummaryPanel(
                                title = "Contrast Sensitivity",
                                metricValue = String.format(Locale.US, "%.2f", logCs),
                                metricUnit = "logCS (${(thresholdContrast * 100).toInt()}% threshold)",
                                confidence = if (app.prefs.isCalibrated) ConfidenceLevel.HIGH else ConfidenceLevel.MEDIUM,
                                explanation = "Higher logCS reflects detecting lower contrast differences between the shape and paper.",
                                limitations = "Display gamma, 8-bit color quantization, and room glare strongly limit low-contrast precision on phones.",
                                onDone = onBack,
                                onRepeat = { startMain() }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ColorVisionScreen(onBack: () -> Unit) {
    val app = LocalContext.current.applicationContext as SightScopeApp
    val scope = rememberCoroutineScope()
    val plates = remember {
        listOf(
            ColorPlateShape.CIRCLE to 0.9f,
            ColorPlateShape.SQUARE to 0.7f,
            ColorPlateShape.TRIANGLE to 0.55f,
            ColorPlateShape.CIRCLE to 0.35f,
            ColorPlateShape.SQUARE to 0.2f
        )
    }

    var stage by remember { mutableStateOf(SessionStage.INTRO) }
    var idx by remember { mutableIntStateOf(0) }
    var correctCount by remember { mutableIntStateOf(0) }

    fun submit(choice: ColorPlateShape) {
        if (choice == plates[idx].first) correctCount++
        if (idx + 1 < plates.size) {
            idx++
        } else {
            val pct = (correctCount * 100.0) / plates.size
            scope.launch {
                app.repository.saveResult(
                    testId = "color_vision",
                    title = "Color Perception",
                    score = pct / 100.0,
                    formattedValue = "$correctCount / ${plates.size}",
                    unit = "${pct.toInt()}% plates matched",
                    confidence = ConfidenceLevel.MEDIUM,
                    note = "Procedural RGB color plates"
                )
            }
            stage = SessionStage.RESULT
        }
    }

    Scaffold(containerColor = SightColors.Canvas) { padding ->
        LazyColumn(modifier = Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(bottom = 28.dp)) {
            item {
                GradientHeroHeader("Color Perception", "Original procedural dot-plate screening.", onBack = onBack)
            }
            item {
                Column(modifier = Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    when (stage) {
                        SessionStage.INTRO -> {
                            NonDiagnosticBanner()
                            Text("Disable night-shift or blue-light filters before starting. Select the hidden shape inside each dot pattern.", style = SightTypography.Body, color = SightColors.Ink)
                            Button(
                                onClick = { idx = 0; correctCount = 0; stage = SessionStage.MAIN },
                                modifier = Modifier.fillMaxWidth().height(54.dp),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = SightColors.DeepSage)
                            ) { Text("Begin Plates") }
                        }
                        SessionStage.PRACTICE, SessionStage.MAIN -> {
                            Text("PLATE ${idx + 1} OF ${plates.size}", style = SightTypography.Overline, color = SightColors.DeepSage)
                            val (shape, dist) = plates[idx]
                            ColorPlateCanvas(seed = idx * 7919 + 13, shape = shape, colorDistance = dist)
                            val choices = listOf(
                                "Circle" to ColorPlateShape.CIRCLE,
                                "Square" to ColorPlateShape.SQUARE,
                                "Triangle" to ColorPlateShape.TRIANGLE,
                                "None" to ColorPlateShape.NONE
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                choices.chunked(2).forEach { pair ->
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                        pair.forEach { (lbl, s) ->
                                            OutlinedButton(
                                                onClick = { submit(s) },
                                                modifier = Modifier.weight(1f).height(48.dp),
                                                shape = RoundedCornerShape(12.dp)
                                            ) { Text(lbl, maxLines = 1) }
                                        }
                                    }
                                }
                            }
                        }
                        SessionStage.RESULT -> {
                            ResultSummaryPanel(
                                title = "Color Perception",
                                metricValue = "$correctCount / ${plates.size}",
                                metricUnit = "${(correctCount * 100) / plates.size}% plates identified",
                                confidence = ConfidenceLevel.MEDIUM,
                                explanation = "Higher plate counts reflect stronger hue separation across red-green confusion axes.",
                                limitations = "Unverified phone OLED color calibration and blue-light filters can alter plate difficulty; not an Ishihara clinical exam.",
                                onDone = onBack,
                                onRepeat = { idx = 0; correctCount = 0; stage = SessionStage.MAIN }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ReactionTimeScreen(onBack: () -> Unit) {
    val app = LocalContext.current.applicationContext as SightScopeApp
    val scope = rememberCoroutineScope()
    val totalTrials = 8

    var stage by remember { mutableStateOf(SessionStage.INTRO) }
    var trial by remember { mutableIntStateOf(0) }
    var active by remember { mutableStateOf(false) }
    var statusText by remember { mutableStateOf("Wait for target...") }
    var stimulusTimeNs by remember { mutableLongStateOf(0L) }
    val validTimes = remember { mutableStateListOf<Long>() }
    var falseStarts by remember { mutableIntStateOf(0) }

    LaunchedEffect(stage, trial) {
        if (stage == SessionStage.MAIN) {
            active = false
            statusText = "Wait for the target to light up..."
            delay(Random.nextLong(1200L, 3000L))
            active = true
            stimulusTimeNs = System.nanoTime()
            statusText = "TAP NOW!"
        }
    }

    fun onTapPad() {
        if (!active) {
            falseStarts++
            statusText = "Too early! Wait for green."
            return
        }
        val elapsedMs = ((System.nanoTime() - stimulusTimeNs) / 1_000_000L).coerceAtLeast(1L)
        validTimes.add(elapsedMs)
        active = false
        if (trial + 1 < totalTrials) {
            trial++
        } else {
            val meanMs = if (validTimes.isEmpty()) 0.0 else validTimes.average()
            scope.launch {
                app.repository.saveResult(
                    testId = "reaction_time",
                    title = "Reaction Time",
                    score = meanMs,
                    formattedValue = "${meanMs.toInt()}",
                    unit = "ms mean ($falseStarts false starts)",
                    confidence = if (falseStarts <= 1) ConfidenceLevel.HIGH else ConfidenceLevel.MEDIUM,
                    note = "$totalTrials visual-motor trials"
                )
            }
            stage = SessionStage.RESULT
        }
    }

    Scaffold(containerColor = SightColors.Canvas) { padding ->
        LazyColumn(modifier = Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(bottom = 28.dp)) {
            item { GradientHeroHeader("Reaction Time", "Simple visual-motor response speed.", onBack = onBack) }
            item {
                Column(modifier = Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    when (stage) {
                        SessionStage.INTRO -> {
                            NonDiagnosticBanner()
                            Text("Tap the target area as soon as the center reticle turns sage green. Completed across $totalTrials trials.", style = SightTypography.Body, color = SightColors.Ink)
                            Button(
                                onClick = {
                                    trial = 0; falseStarts = 0; validTimes.clear()
                                    stage = SessionStage.MAIN
                                },
                                modifier = Modifier.fillMaxWidth().height(54.dp),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = SightColors.DeepSage)
                            ) { Text("Start Reaction Test") }
                        }
                        SessionStage.PRACTICE, SessionStage.MAIN -> {
                            Text("TRIAL ${trial + 1} OF $totalTrials", style = SightTypography.Overline, color = SightColors.DeepSage)
                            Card(
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(containerColor = if (active) SightColors.SoftSage else SightColors.Surface),
                                border = BorderStroke(1.5.dp, if (active) SightColors.Success else SightColors.Border),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(260.dp)
                                    .clickable { onTapPad() }
                            ) {
                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        FocusTargetCanvas(
                                            modifier = Modifier.size(110.dp),
                                            ringColor = if (active) SightColors.Success else SightColors.Border,
                                            centerColor = if (active) SightColors.Success else SightColors.MutedText
                                        )
                                        Spacer(Modifier.height(14.dp))
                                        Text(statusText, style = SightTypography.CardTitle, color = SightColors.Ink)
                                    }
                                }
                            }
                        }
                        SessionStage.RESULT -> {
                            val meanMs = if (validTimes.isEmpty()) 0 else validTimes.average().toInt()
                            ResultSummaryPanel(
                                title = "Reaction Time",
                                metricValue = "$meanMs",
                                metricUnit = "ms average ($falseStarts false starts)",
                                confidence = if (falseStarts <= 1) ConfidenceLevel.HIGH else ConfidenceLevel.MEDIUM,
                                explanation = "Measures combined visual detection and finger tap motor latency across $totalTrials trials.",
                                limitations = "Touch-screen sampling latency (typically 20–60 ms) varies by phone refresh rate.",
                                onDone = onBack,
                                onRepeat = { trial = 0; falseStarts = 0; validTimes.clear(); stage = SessionStage.MAIN }
                            )
                        }
                    }
                }
            }
        }
    }
}
