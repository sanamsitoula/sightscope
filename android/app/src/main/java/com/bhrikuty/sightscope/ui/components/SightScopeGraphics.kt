package com.bhrikuty.sightscope.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bhrikuty.sightscope.core.testengine.ConfidenceLevel
import com.bhrikuty.sightscope.theme.SightColors
import com.bhrikuty.sightscope.theme.SightTypography
import java.util.Random
import kotlin.math.abs
import kotlin.math.min

enum class OptotypeShape { TUMBLING_E, LANDOLT_C }
enum class ColorPlateShape { CIRCLE, SQUARE, TRIANGLE, NONE }

@Composable
fun EyeMarkCanvas(modifier: Modifier = Modifier.size(44.dp)) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val eye = Path().apply {
            moveTo(w * 0.1f, h * 0.5f)
            cubicTo(w * 0.3f, h * 0.2f, w * 0.7f, h * 0.2f, w * 0.9f, h * 0.5f)
            cubicTo(w * 0.7f, h * 0.8f, w * 0.3f, h * 0.8f, w * 0.1f, h * 0.5f)
            close()
        }
        drawPath(eye, color = SightColors.Canvas)
        drawCircle(color = SightColors.Sage, radius = min(w, h) * 0.22f)
        drawCircle(color = SightColors.Ink, radius = min(w, h) * 0.09f)
        drawCircle(
            color = SightColors.Gold,
            radius = min(w, h) * 0.04f,
            center = Offset(w * 0.56f, h * 0.43f)
        )
    }
}

@Composable
fun FocusTargetCanvas(
    modifier: Modifier = Modifier,
    ringColor: Color = SightColors.Sage,
    centerColor: Color = SightColors.DeepSage
) {
    Canvas(modifier = modifier) {
        val r = min(size.width, size.height) * 0.42f
        drawCircle(color = ringColor, radius = r, style = Stroke(width = 4f))
        drawCircle(color = ringColor.copy(alpha = 0.5f), radius = r * 0.65f, style = Stroke(width = 3f))
        drawCircle(color = centerColor, radius = r * 0.28f)
        val cx = size.width / 2f
        val cy = size.height / 2f
        drawLine(ringColor, Offset(cx - r * 1.15f, cy), Offset(cx - r * 0.78f, cy), strokeWidth = 4f)
        drawLine(ringColor, Offset(cx + r * 0.78f, cy), Offset(cx + r * 1.15f, cy), strokeWidth = 4f)
        drawLine(ringColor, Offset(cx, cy - r * 1.15f), Offset(cx, cy - r * 0.78f), strokeWidth = 4f)
        drawLine(ringColor, Offset(cx, cy + r * 0.78f), Offset(cx, cy + r * 1.15f), strokeWidth = 4f)
    }
}

@Composable
fun OptotypeCanvas(
    shape: OptotypeShape,
    heightPx: Float,
    strokePx: Float,
    orientationDeg: Int,
    contrast: Float = 1.0f,
    modifier: Modifier = Modifier
) {
    val safeHeightPx = heightPx.coerceIn(18f, 440f)
    val safeStrokePx = (safeHeightPx / 5f).coerceAtLeast(3f)
    val inkColor = SightColors.StimulusInk.copy(alpha = contrast.coerceIn(0.03f, 1.0f))

    val boxDp = with(LocalDensity.current) { (safeHeightPx * 1.5f).coerceAtLeast(180f).toDp() }

    Box(
        modifier = modifier
            .size(boxDp)
            .background(SightColors.StimulusPaper, RoundedCornerShape(16.dp)),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(with(LocalDensity.current) { safeHeightPx.toDp() })) {
            val h = size.height
            val s = safeStrokePx.coerceAtMost(h / 3.5f)
            rotate(degrees = -orientationDeg.toFloat()) {
                if (shape == OptotypeShape.TUMBLING_E) {
                    drawRect(inkColor, topLeft = Offset.Zero, size = Size(s, h))
                    drawRect(inkColor, topLeft = Offset.Zero, size = Size(h, s))
                    drawRect(inkColor, topLeft = Offset(0f, (h - s) / 2f), size = Size(h, s))
                    drawRect(inkColor, topLeft = Offset(0f, h - s), size = Size(h, s))
                } else {
                    drawCircle(
                        color = inkColor,
                        radius = (h - s) / 2f,
                        style = Stroke(width = s)
                    )
                    drawRect(
                        color = SightColors.StimulusPaper,
                        topLeft = Offset(h - s * 1.25f, (h - s) / 2f),
                        size = Size(s * 1.35f, s)
                    )
                }
            }
        }
    }
}

@Composable
fun ColorPlateCanvas(
    seed: Int,
    shape: ColorPlateShape,
    colorDistance: Float,
    modifier: Modifier = Modifier.size(260.dp)
) {
    Canvas(modifier = modifier) {
        val rnd = Random(seed.toLong())
        val cx = size.width / 2f
        val cy = size.height / 2f
        val r = min(size.width, size.height) * 0.32f
        val bgHue = 45f
        val fgHue = (bgHue + 60f + 90f * (1f - colorDistance)) % 360f

        for (i in 0 until 420) {
            val x = rnd.nextFloat() * size.width
            val y = rnd.nextFloat() * size.height
            val dotR = 4f + rnd.nextFloat() * 7f
            val dx = x - cx
            val dy = y - cy
            val inFigure = when (shape) {
                ColorPlateShape.NONE -> false
                ColorPlateShape.CIRCLE -> (dx * dx + dy * dy) <= r * r
                ColorPlateShape.SQUARE -> abs(dx) <= r * 0.8f && abs(dy) <= r * 0.8f
                ColorPlateShape.TRIANGLE -> {
                    if (dy > r * 0.8f) false else {
                        val topY = -r
                        val leftEdge = topY + (r * 0.8f - topY) * ((dx + r * 0.9f) / (r * 0.9f))
                        val rightEdge = topY + (r * 0.8f - topY) * ((r * 0.9f - dx) / (r * 0.9f))
                        dy >= leftEdge && dy >= rightEdge && dy <= r * 0.8f
                    }
                }
            }
            val hue = if (inFigure) fgHue else bgHue
            val lightness = 0.45f + rnd.nextFloat() * 0.15f
            val saturation = 0.55f + rnd.nextFloat() * 0.2f
            drawCircle(
                color = Color.hsl(hue, saturation, lightness),
                radius = dotR,
                center = Offset(x, y)
            )
        }
    }
}

@Composable
fun GradientHeroHeader(
    title: String,
    subtitle: String,
    onBack: (() -> Unit)? = null
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(SightColors.DeepInk, SightColors.Ink)
                )
            )
            .padding(horizontal = 24.dp, vertical = 24.dp)
    ) {
        Column {
            if (onBack != null) {
                IconButton(onClick = onBack, modifier = Modifier.padding(bottom = 6.dp)) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = Color.White
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                EyeMarkCanvas(modifier = Modifier.size(38.dp))
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(title, style = SightTypography.Hero, color = Color.White)
                    Spacer(Modifier.height(2.dp))
                    Text(
                        subtitle,
                        style = SightTypography.Secondary,
                        color = Color.White.copy(alpha = 0.78f)
                    )
                }
            }
        }
    }
}

@Composable
fun NonDiagnosticBanner(
    text: String = "Educational self-assessment only — not a medical diagnosis or prescription. Consult a qualified eye-care professional for any vision concerns."
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SightColors.SoftSage),
        border = BorderStroke(1.dp, SightColors.Border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
            Icon(
                imageVector = Icons.Default.HealthAndSafety,
                contentDescription = null,
                tint = SightColors.DeepSage,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(10.dp))
            Text(text, style = SightTypography.Secondary, color = SightColors.Ink)
        }
    }
}

@Composable
fun OrientationResponsePad(
    onAnswerDeg: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FilledTonalButton(
            onClick = { onAnswerDeg(90) },
            modifier = Modifier.size(width = 120.dp, height = 52.dp),
            shape = RoundedCornerShape(14.dp)
        ) {
            Icon(Icons.Default.KeyboardArrowUp, contentDescription = "Up")
            Spacer(Modifier.width(4.dp))
            Text("Up")
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            FilledTonalButton(
                onClick = { onAnswerDeg(180) },
                modifier = Modifier.size(width = 120.dp, height = 52.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Left")
                Spacer(Modifier.width(4.dp))
                Text("Left")
            }
            FilledTonalButton(
                onClick = { onAnswerDeg(0) },
                modifier = Modifier.size(width = 120.dp, height = 52.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("Right")
                Spacer(Modifier.width(4.dp))
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Right")
            }
        }
        FilledTonalButton(
            onClick = { onAnswerDeg(270) },
            modifier = Modifier.size(width = 120.dp, height = 52.dp),
            shape = RoundedCornerShape(14.dp)
        ) {
            Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Down")
            Spacer(Modifier.width(4.dp))
            Text("Down")
        }
    }
}

@Composable
fun ResultSummaryPanel(
    title: String,
    metricValue: String,
    metricUnit: String,
    confidence: ConfidenceLevel,
    explanation: String,
    limitations: String,
    onDone: () -> Unit,
    onRepeat: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("YOUR RESULT", style = SightTypography.Overline, color = SightColors.MutedText)
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = SightColors.Surface),
            border = BorderStroke(1.dp, SightColors.Border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(title, style = SightTypography.CardTitle, color = SightColors.Ink)
                Spacer(Modifier.height(8.dp))
                Text(metricValue, style = SightTypography.Metric, color = SightColors.Ink)
                if (metricUnit.isNotBlank()) {
                    Text(metricUnit, style = SightTypography.Secondary, color = SightColors.DeepSage, fontWeight = FontWeight.SemiBold)
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    "CONFIDENCE: ${confidence.label.uppercase()}",
                    style = SightTypography.Overline,
                    color = SightColors.DeepSage
                )
                Spacer(Modifier.height(8.dp))
                Text(explanation, style = SightTypography.Body, color = SightColors.Ink)
            }
        }
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = SightColors.WarmStone),
            border = BorderStroke(1.dp, SightColors.Border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("LIMITATIONS & CONTEXT", style = SightTypography.Overline, color = SightColors.MutedText)
                Spacer(Modifier.height(6.dp))
                Text(limitations, style = SightTypography.Secondary, color = SightColors.Ink)
            }
        }
        NonDiagnosticBanner()
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = onRepeat,
                modifier = Modifier.weight(1f).height(50.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("Run Again")
            }
            Button(
                onClick = onDone,
                modifier = Modifier.weight(1f).height(50.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SightColors.DeepSage)
            ) {
                Text("Done")
            }
        }
    }
}
