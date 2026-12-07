package com.bhrikuty.sightscope.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BlurOn
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PersonOutline
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.RemoveRedEye
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.bhrikuty.sightscope.SightScopeApp
import com.bhrikuty.sightscope.core.scientific.CalibrationMath
import com.bhrikuty.sightscope.core.scientific.CardReferenceEdge
import com.bhrikuty.sightscope.theme.SightColors
import com.bhrikuty.sightscope.theme.SightTypography
import com.bhrikuty.sightscope.ui.components.GradientHeroHeader
import com.bhrikuty.sightscope.ui.components.NonDiagnosticBanner
import java.text.DateFormat
import java.util.Date
import kotlin.math.roundToInt

@Composable
fun DisclaimerScreen(onAccepted: () -> Unit) {
    val points = listOf(
        Triple(
            Icons.Default.Science,
            "Science-inspired screening",
            "SightScope screens aspects of your vision using science-inspired tests. It is an educational self-assessment, not a medical device."
        ),
        Triple(
            Icons.Default.Info,
            "Results depend on conditions",
            "Screen size, brightness, ambient lighting, and viewing distance affect results, so scores should not be treated as clinical measurements."
        ),
        Triple(
            Icons.Default.Lock,
            "Private by default",
            "Everything stays locally on this device. Nothing is uploaded, and there is no login or tracking."
        )
    )

    Scaffold(containerColor = SightColors.Canvas) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            item {
                GradientHeroHeader(
                    title = "SightScope",
                    subtitle = "See how you see. Vision, measured with clarity."
                )
            }
            item {
                Column(
                    modifier = Modifier.padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Before you begin", style = SightTypography.SectionTitle, color = SightColors.Ink)
                    points.forEach { (icon, title, body) ->
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = SightColors.Surface),
                            border = BorderStroke(1.dp, SightColors.Border),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.Top) {
                                Icon(icon, contentDescription = null, tint = SightColors.DeepSage)
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text(title, style = SightTypography.CardTitle, color = SightColors.Ink)
                                    Spacer(Modifier.height(4.dp))
                                    Text(body, style = SightTypography.Secondary, color = SightColors.MutedText)
                                }
                            }
                        }
                    }
                    NonDiagnosticBanner()
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = onAccepted,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = SightColors.DeepSage)
                    ) {
                        Text("I understand, continue", style = SightTypography.CardTitle)
                    }
                }
            }
        }
    }
}

private data class TestEntry(
    val title: String,
    val subtitle: String,
    val route: String,
    val icon: ImageVector
)

@Composable
fun HomeDashboardScreen(onNavigate: (String) -> Unit) {
    val app = LocalContext.current.applicationContext as SightScopeApp
    val history by app.repository.observeHistory().collectAsState(initial = emptyList())
    val calibratedPpi by app.prefs.calibratedPpiFlow.collectAsState()
    val isCalibrated = CalibrationMath.isValidPpi(calibratedPpi.toDouble())

    val phase1Tests = remember {
        listOf(
            TestEntry("Visual Acuity", "Measure clarity at distance", "test/visual_acuity", Icons.Default.RemoveRedEye),
            TestEntry("Near Vision & Reading", "Comfortable reading print size", "test/near_vision", Icons.Default.MenuBook),
            TestEntry("Contrast Sensitivity", "Detecting faint shapes", "test/contrast", Icons.Default.Contrast),
            TestEntry("Color Perception", "Procedural color-plate screening", "test/color_vision", Icons.Default.Palette),
            TestEntry("Reaction Time", "Visual-motor response speed", "test/reaction_time", Icons.Default.Bolt)
        )
    }

    val phase2Tests = remember {
        listOf(
            TestEntry("Depth Perception", "On-screen depth-cue judgment", "test/depth", Icons.Default.Layers),
            TestEntry("Peripheral Awareness", "Noticing events near the edge", "test/peripheral", Icons.Default.Visibility),
            TestEntry("Visual Attention", "Finding an odd-colored target", "test/attention", Icons.Default.CenterFocusStrong),
            TestEntry("Visual Memory", "Remembering colored items briefly", "test/memory", Icons.Default.GridView),
            TestEntry("Motion Perception", "Sensitivity to coherent motion", "test/motion", Icons.Default.BlurOn),
            TestEntry("Eye Fatigue Survey", "Self-report of recent eye comfort", "test/fatigue", Icons.Default.SelfImprovement)
        )
    }

    Scaffold(containerColor = SightColors.Canvas) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(bottom = 32.dp)
        ) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(SightColors.DeepInk)
                ) {
                    GradientHeroHeader(
                        title = "SightScope",
                        subtitle = "Your personal vision laboratory."
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        TopIconBtn(Icons.Default.ShowChart, "Trends") { onNavigate("trends") }
                        TopIconBtn(Icons.Default.PersonOutline, "Profile") { onNavigate("profile") }
                        TopIconBtn(Icons.Default.History, "History") { onNavigate("history") }
                        TopIconBtn(Icons.Default.MenuBook, "Learn") { onNavigate("education") }
                        TopIconBtn(Icons.Default.Straighten, "Calibrate") { onNavigate("calibration") }
                        TopIconBtn(Icons.Default.PrivacyTip, "Privacy") { onNavigate("privacy") }
                    }
                }
            }

            item {
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Calibration + Last session card
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = SightColors.Surface),
                        border = BorderStroke(1.dp, SightColors.Border),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onNavigate("calibration") }
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Straighten, contentDescription = null, tint = SightColors.DeepSage)
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    if (isCalibrated) "Screen Calibrated (${calibratedPpi.roundToInt()} PPI)" else "Calibrate Screen Size",
                                    style = SightTypography.CardTitle,
                                    color = SightColors.Ink
                                )
                                val lastSession = history.firstOrNull()?.let {
                                    "Last session: ${DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(it.timestampMs))}"
                                } ?: "No sessions recorded yet — tap to verify card PPI"
                                Text(lastSession, style = SightTypography.Secondary, color = SightColors.MutedText)
                            }
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = SightColors.MutedText)
                        }
                    }

                    DashboardRow(
                        TestEntry("Eye Wellness", "20-20-20 reminders & one-minute reset", "wellness", Icons.Default.SelfImprovement),
                        onClick = { onNavigate("wellness") }
                    )

                    Spacer(Modifier.height(4.dp))
                    Text("CORE SCREENING", style = SightTypography.Overline, color = SightColors.MutedText)
                    phase1Tests.forEach { entry ->
                        DashboardRow(entry = entry, onClick = { onNavigate(entry.route) })
                    }

                    Spacer(Modifier.height(8.dp))
                    Text("PERCEPTION LAB", style = SightTypography.Overline, color = SightColors.MutedText)
                    phase2Tests.forEach { entry ->
                        DashboardRow(entry = entry, onClick = { onNavigate(entry.route) })
                    }
                }
            }
        }
    }
}

@Composable
private fun TopIconBtn(icon: ImageVector, label: String, onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(icon, contentDescription = label, tint = Color.White)
    }
}

@Composable
private fun DashboardRow(entry: TestEntry, onClick: () -> Unit) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SightColors.Surface),
        border = BorderStroke(1.dp, SightColors.Border),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(entry.icon, contentDescription = null, tint = SightColors.Ink, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(entry.title, style = SightTypography.CardTitle, color = SightColors.Ink)
                Text(entry.subtitle, style = SightTypography.Secondary, color = SightColors.MutedText)
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = SightColors.MutedText)
        }
    }
}

@Composable
fun CalibrationScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val app = context.applicationContext as SightScopeApp
    val metrics = context.resources.displayMetrics
    val defaultPpi = CalibrationMath.defaultDisplayPpi(
        xdpi = metrics.xdpi.toDouble(),
        ydpi = metrics.ydpi.toDouble(),
        densityDpi = metrics.densityDpi
    )
    val initialPpi = if (app.prefs.isCalibrated) app.prefs.calibratedPpi.toDouble() else defaultPpi
    val maxHeightPx = (metrics.heightPixels * 0.62).coerceAtLeast(360.0)
    val density = LocalDensity.current

    Scaffold(containerColor = SightColors.Canvas) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(bottom = 28.dp)
        ) {
            item {
                GradientHeroHeader(
                    title = "Calibration",
                    subtitle = "Match a standard ID-1 card (85.6 × 53.98 mm) to calibrate true PPI.",
                    onBack = onBack
                )
            }
            item {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 16.dp)
                ) {
                    val maxWidthPx = constraints.maxWidth.toDouble().coerceAtLeast(100.0)
                    val longEdgeCanFit = CalibrationMath.maxFittingEdgePx(
                        maxWidthPx = maxWidthPx,
                        maxHeightPx = maxHeightPx,
                        referenceEdge = CardReferenceEdge.LONG_EDGE
                    ) >= CalibrationMath.mmToPixels(CalibrationMath.CREDIT_CARD_LONG_EDGE_MM, defaultPpi * 0.85)

                    var selectedEdge by remember(maxWidthPx, maxHeightPx) {
                        val savedEdge = app.prefs.calibrationEdge
                        val initial = if (
                            savedEdge != null &&
                            CalibrationMath.canFitCard(maxWidthPx, maxHeightPx, initialPpi, savedEdge)
                        ) {
                            savedEdge
                        } else {
                            CalibrationMath.recommendedCardEdge(maxWidthPx, maxHeightPx, initialPpi)
                        }
                        mutableStateOf(initial)
                    }

                    val sliderRange = CalibrationMath.calibrationSliderRangePx(
                        maxWidthPx = maxWidthPx,
                        maxHeightPx = maxHeightPx,
                        referenceEdge = selectedEdge
                    )

                    var cardEdgePx by remember(maxWidthPx, maxHeightPx) {
                        val startPx = CalibrationMath.mmToPixels(selectedEdge.edgeMm, initialPpi).toFloat()
                        mutableFloatStateOf(startPx.coerceIn(sliderRange.start, sliderRange.endInclusive))
                    }

                    val safeEdgePx = cardEdgePx.coerceIn(sliderRange.start, sliderRange.endInclusive)
                    val computedPpi = CalibrationMath.ppiFromPhysicalEdge(
                        measuredEdgePx = safeEdgePx.toDouble(),
                        physicalEdgeMm = selectedEdge.edgeMm
                    )
                    val (outlineWidthPx, outlineHeightPx) = CalibrationMath.cardOutlineSizePx(
                        edgePx = safeEdgePx.toDouble(),
                        referenceEdge = selectedEdge
                    )
                    val boxWidthDp = with(density) { outlineWidthPx.toFloat().toDp() }
                    val boxHeightDp = with(density) { outlineHeightPx.toFloat().toDp() }
                    val cornerRadiusPx = CalibrationMath.mmToPixels(3.18, computedPpi).toFloat()

                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                "Hold a standard payment or ID card flat against the screen in ${if (selectedEdge == CardReferenceEdge.SHORT_EDGE) "portrait (vertical)" else "landscape (horizontal)"} orientation and match its ${selectedEdge.edgeMm} mm width.",
                                style = SightTypography.Body,
                                color = SightColors.Ink
                            )

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                CardReferenceEdge.entries.forEach { edge ->
                                    val enabled = edge == CardReferenceEdge.SHORT_EDGE || longEdgeCanFit
                                    FilterChip(
                                        selected = selectedEdge == edge,
                                        enabled = enabled,
                                        onClick = {
                                            if (edge != selectedEdge) {
                                                val nextRange = CalibrationMath.calibrationSliderRangePx(
                                                    maxWidthPx = maxWidthPx,
                                                    maxHeightPx = maxHeightPx,
                                                    referenceEdge = edge
                                                )
                                                val nextPx = CalibrationMath.mmToPixels(edge.edgeMm, computedPpi).toFloat()
                                                selectedEdge = edge
                                                cardEdgePx = nextPx.coerceIn(nextRange.start, nextRange.endInclusive)
                                            }
                                        },
                                        label = { Text(edge.label, maxLines = 1) }
                                    )
                                }
                            }
                            if (!longEdgeCanFit) {
                                Text(
                                    "Horizontal (85.60 mm) exceeds this screen's width; vertical (53.98 mm) matches your full card without clipping.",
                                    style = SightTypography.Secondary,
                                    color = SightColors.MutedText
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(SightColors.WarmStone, RoundedCornerShape(16.dp))
                                .padding(vertical = 16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.size(width = boxWidthDp, height = boxHeightDp)) {
                                drawRoundRect(
                                    color = SightColors.DeepSage,
                                    cornerRadius = CornerRadius(cornerRadiusPx, cornerRadiusPx),
                                    style = Stroke(width = 5f)
                                )
                                if (selectedEdge == CardReferenceEdge.SHORT_EDGE) {
                                    drawLine(
                                        color = SightColors.Sage,
                                        start = Offset(size.width * 0.25f, 16f),
                                        end = Offset(size.width * 0.25f, size.height - 16f),
                                        strokeWidth = 10f
                                    )
                                } else {
                                    drawLine(
                                        color = SightColors.Sage,
                                        start = Offset(16f, size.height * 0.28f),
                                        end = Offset(size.width - 16f, size.height * 0.28f),
                                        strokeWidth = 10f
                                    )
                                }
                            }
                        }

                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                FilledTonalIconButton(
                                    onClick = {
                                        cardEdgePx = (safeEdgePx - 1f).coerceIn(sliderRange.start, sliderRange.endInclusive)
                                    },
                                    enabled = safeEdgePx > sliderRange.start
                                ) {
                                    Icon(Icons.Default.Remove, contentDescription = "Decrease card width")
                                }
                                Slider(
                                    value = safeEdgePx,
                                    onValueChange = { cardEdgePx = it },
                                    valueRange = sliderRange,
                                    modifier = Modifier.weight(1f)
                                )
                                FilledTonalIconButton(
                                    onClick = {
                                        cardEdgePx = (safeEdgePx + 1f).coerceIn(sliderRange.start, sliderRange.endInclusive)
                                    },
                                    enabled = safeEdgePx < sliderRange.endInclusive
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = "Increase card width")
                                }
                            }

                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = SightColors.Surface),
                                border = BorderStroke(1.dp, SightColors.Border),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text("CALIBRATED SCREEN DENSITY", style = SightTypography.Overline, color = SightColors.MutedText)
                                    Text("${computedPpi.roundToInt()} PPI", style = SightTypography.Hero, color = SightColors.Ink)
                                    Text(
                                        "Matched width: ${selectedEdge.edgeMm} mm (${safeEdgePx.roundToInt()} px) · System display PPI: ${defaultPpi.roundToInt()} PPI · Viewing guidance: 40 cm (Near) / 2 m (Acuity) in even indoor light.",
                                        style = SightTypography.Secondary,
                                        color = SightColors.MutedText
                                    )
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(
                                    onClick = {
                                        app.prefs.clearCalibration()
                                        val resetEdge = CalibrationMath.recommendedCardEdge(
                                            maxWidthPx = maxWidthPx,
                                            maxHeightPx = maxHeightPx,
                                            ppi = defaultPpi
                                        )
                                        val resetRange = CalibrationMath.calibrationSliderRangePx(
                                            maxWidthPx = maxWidthPx,
                                            maxHeightPx = maxHeightPx,
                                            referenceEdge = resetEdge
                                        )
                                        selectedEdge = resetEdge
                                        cardEdgePx = CalibrationMath.mmToPixels(resetEdge.edgeMm, defaultPpi)
                                            .toFloat()
                                            .coerceIn(resetRange.start, resetRange.endInclusive)
                                    },
                                    modifier = Modifier.weight(1f).height(50.dp),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Text("Reset")
                                }
                                Button(
                                    onClick = {
                                        app.prefs.saveCalibration(
                                            ppi = computedPpi.toFloat(),
                                            edge = selectedEdge
                                        )
                                        onBack()
                                    },
                                    modifier = Modifier.weight(1f).height(50.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = SightColors.DeepSage)
                                ) {
                                    Text("Save Calibration")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
