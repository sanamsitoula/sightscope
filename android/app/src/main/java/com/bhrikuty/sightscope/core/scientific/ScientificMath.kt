package com.bhrikuty.sightscope.core.scientific

import kotlin.math.PI
import kotlin.math.atan
import kotlin.math.log10
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sqrt
import kotlin.math.tan

object Units {
    const val MM_PER_INCH = 25.4
    const val ARCMIN_PER_DEGREE = 60.0
    const val RADIANS_PER_DEGREE = PI / 180.0

    fun inchesToMm(inches: Double): Double = inches * MM_PER_INCH
    fun mmToInches(mm: Double): Double = mm / MM_PER_INCH
    fun degreesToRadians(deg: Double): Double = deg * RADIANS_PER_DEGREE
    fun arcminToRadians(arcmin: Double): Double = degreesToRadians(arcmin / ARCMIN_PER_DEGREE)
    fun radiansToArcmin(rad: Double): Double = rad / RADIANS_PER_DEGREE * ARCMIN_PER_DEGREE
}

object VisualAngle {
    fun sizeMm(viewingDistanceMm: Double, visualAngleArcmin: Double): Double {
        val halfRad = Units.arcminToRadians(visualAngleArcmin) / 2.0
        return 2.0 * viewingDistanceMm * tan(halfRad)
    }

    fun arcmin(viewingDistanceMm: Double, sizeMm: Double): Double {
        val halfRad = atan(sizeMm / (2.0 * viewingDistanceMm))
        return Units.radiansToArcmin(2.0 * halfRad)
    }
}

enum class CardReferenceEdge(val edgeMm: Double, val label: String) {
    SHORT_EDGE(CalibrationMath.CREDIT_CARD_SHORT_EDGE_MM, "Vertical (53.98 mm)"),
    LONG_EDGE(CalibrationMath.CREDIT_CARD_LONG_EDGE_MM, "Horizontal (85.60 mm)")
}

object CalibrationMath {
    const val CREDIT_CARD_LONG_EDGE_MM = 85.60
    const val CREDIT_CARD_SHORT_EDGE_MM = 53.98
    const val MIN_VALID_PPI = 60.0
    const val MAX_VALID_PPI = 1200.0
    const val MIN_CALIBRATION_PPI = 80.0
    const val MAX_CALIBRATION_PPI = 800.0

    fun isValidPpi(ppi: Double): Boolean = ppi.isFinite() && ppi in MIN_VALID_PPI..MAX_VALID_PPI

    /**
     * Derives the best uncalibrated physical PPI from Android DisplayMetrics values,
     * preferring hardware xdpi/ydpi over the bucketed logical densityDpi.
     */
    fun defaultDisplayPpi(xdpi: Double, ydpi: Double, densityDpi: Int): Double {
        val validX = xdpi.takeIf { isValidPpi(it) }
        val validY = ydpi.takeIf { isValidPpi(it) }
        return when {
            validX != null && validY != null -> (validX + validY) / 2.0
            validX != null -> validX
            validY != null -> validY
            isValidPpi(densityDpi.toDouble()) -> densityDpi.toDouble()
            else -> 160.0
        }
    }

    fun ppiFromPhysicalEdge(measuredEdgePx: Double, physicalEdgeMm: Double): Double {
        require(measuredEdgePx > 0 && physicalEdgeMm > 0)
        return measuredEdgePx / Units.mmToInches(physicalEdgeMm)
    }

    fun mmToPixels(mm: Double, ppi: Double): Double = Units.mmToInches(mm) * ppi
    fun pixelsToMm(px: Double, ppi: Double): Double = Units.inchesToMm(px / ppi)

    fun ppiFromDiagonal(widthPx: Double, heightPx: Double, diagonalInches: Double): Double {
        require(diagonalInches > 0)
        return sqrt(widthPx * widthPx + heightPx * heightPx) / diagonalInches
    }

    /**
     * Returns (widthPx, heightPx) of an ISO/IEC 7810 ID-1 card outline whose
     * horizontal width corresponds to [edgePx] for the given [referenceEdge].
     */
    fun cardOutlineSizePx(edgePx: Double, referenceEdge: CardReferenceEdge): Pair<Double, Double> {
        require(edgePx > 0)
        val heightPx = when (referenceEdge) {
            CardReferenceEdge.SHORT_EDGE -> edgePx * (CREDIT_CARD_LONG_EDGE_MM / CREDIT_CARD_SHORT_EDGE_MM)
            CardReferenceEdge.LONG_EDGE -> edgePx * (CREDIT_CARD_SHORT_EDGE_MM / CREDIT_CARD_LONG_EDGE_MM)
        }
        return edgePx to heightPx
    }

    /**
     * Maximum horizontal card edge in pixels that fits both [maxWidthPx] and [maxHeightPx]
     * without clipping or distorting the card's ISO aspect ratio.
     */
    fun maxFittingEdgePx(
        maxWidthPx: Double,
        maxHeightPx: Double,
        referenceEdge: CardReferenceEdge
    ): Double {
        if (maxWidthPx <= 0 || maxHeightPx <= 0) return 0.0
        val heightRatio = when (referenceEdge) {
            CardReferenceEdge.SHORT_EDGE -> CREDIT_CARD_LONG_EDGE_MM / CREDIT_CARD_SHORT_EDGE_MM
            CardReferenceEdge.LONG_EDGE -> CREDIT_CARD_SHORT_EDGE_MM / CREDIT_CARD_LONG_EDGE_MM
        }
        return min(maxWidthPx, maxHeightPx / heightRatio)
    }

    fun canFitCard(
        maxWidthPx: Double,
        maxHeightPx: Double,
        ppi: Double,
        referenceEdge: CardReferenceEdge
    ): Boolean {
        if (!isValidPpi(ppi)) return false
        val neededEdgePx = mmToPixels(referenceEdge.edgeMm, ppi)
        return neededEdgePx <= maxFittingEdgePx(maxWidthPx, maxHeightPx, referenceEdge)
    }

    fun recommendedCardEdge(
        maxWidthPx: Double,
        maxHeightPx: Double,
        ppi: Double
    ): CardReferenceEdge {
        return when {
            maxWidthPx >= maxHeightPx && canFitCard(maxWidthPx, maxHeightPx, ppi, CardReferenceEdge.LONG_EDGE) ->
                CardReferenceEdge.LONG_EDGE
            canFitCard(maxWidthPx, maxHeightPx, ppi, CardReferenceEdge.SHORT_EDGE) ->
                CardReferenceEdge.SHORT_EDGE
            canFitCard(maxWidthPx, maxHeightPx, ppi, CardReferenceEdge.LONG_EDGE) ->
                CardReferenceEdge.LONG_EDGE
            else -> CardReferenceEdge.SHORT_EDGE
        }
    }

    /**
     * Computes a physically meaningful slider pixel range that never exceeds the
     * available viewport so the rendered outline always matches the slider value 1:1.
     */
    fun calibrationSliderRangePx(
        maxWidthPx: Double,
        maxHeightPx: Double,
        referenceEdge: CardReferenceEdge
    ): ClosedFloatingPointRange<Float> {
        val minPpiPx = mmToPixels(referenceEdge.edgeMm, MIN_CALIBRATION_PPI)
        val maxPpiPx = mmToPixels(referenceEdge.edgeMm, MAX_CALIBRATION_PPI)
        val fitMaxPx = maxFittingEdgePx(maxWidthPx, maxHeightPx, referenceEdge)
        val upperPx = min(maxPpiPx, fitMaxPx).coerceAtLeast(20.0)
        val lowerPx = min(minPpiPx, upperPx - 10.0).coerceAtLeast(10.0)
        return lowerPx.toFloat()..upperPx.toFloat()
    }
}

data class OptotypeGeometry(
    val logMAR: Double,
    val marArcmin: Double,
    val heightArcmin: Double,
    val strokeArcmin: Double,
    val gapArcmin: Double,
    val heightMm: Double,
    val strokeMm: Double,
    val gapMm: Double,
    val heightPx: Double,
    val strokePx: Double,
    val gapPx: Double,
    val viewingDistanceMm: Double,
    val ppi: Double
)

object OptotypeSizing {
    const val MIN_REPRESENTABLE_HEIGHT_PX = 5.0

    fun minimumAngleOfResolutionArcmin(logMAR: Double): Double = 10.0.pow(logMAR)
    fun decimalAcuity(logMAR: Double): Double = 1.0 / 10.0.pow(logMAR)

    fun minRepresentableLogMar(
        viewingDistanceMm: Double,
        ppi: Double,
        minHeightPx: Double = MIN_REPRESENTABLE_HEIGHT_PX
    ): Double {
        require(viewingDistanceMm > 0 && ppi > 0 && minHeightPx > 0)
        val minHeightMm = CalibrationMath.pixelsToMm(minHeightPx, ppi)
        val heightArcmin = VisualAngle.arcmin(viewingDistanceMm, minHeightMm)
        return log10(heightArcmin / 5.0)
    }

    fun geometry(logMAR: Double, viewingDistanceMm: Double, ppi: Double): OptotypeGeometry {
        val mar = minimumAngleOfResolutionArcmin(logMAR)
        val heightArcmin = 5.0 * mar
        val heightMm = VisualAngle.sizeMm(viewingDistanceMm, heightArcmin)
        val strokeMm = VisualAngle.sizeMm(viewingDistanceMm, mar)
        val gapMm = strokeMm
        return OptotypeGeometry(
            logMAR = logMAR,
            marArcmin = mar,
            heightArcmin = heightArcmin,
            strokeArcmin = mar,
            gapArcmin = mar,
            heightMm = heightMm,
            strokeMm = strokeMm,
            gapMm = gapMm,
            heightPx = CalibrationMath.mmToPixels(heightMm, ppi),
            strokePx = CalibrationMath.mmToPixels(strokeMm, ppi),
            gapPx = CalibrationMath.mmToPixels(gapMm, ppi),
            viewingDistanceMm = viewingDistanceMm,
            ppi = ppi
        )
    }

    fun formatSnellenApprox(logMAR: Double): String {
        val denom = (20.0 * 10.0.pow(logMAR)).toInt().coerceIn(10, 400)
        return "20/$denom"
    }
}
