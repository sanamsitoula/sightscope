package com.bhrikuty.sightscope.core.scientific

import kotlin.math.PI
import kotlin.math.atan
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

object CalibrationMath {
    const val CREDIT_CARD_LONG_EDGE_MM = 85.60
    const val CREDIT_CARD_SHORT_EDGE_MM = 53.98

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
    fun minimumAngleOfResolutionArcmin(logMAR: Double): Double = 10.0.pow(logMAR)
    fun decimalAcuity(logMAR: Double): Double = 1.0 / 10.0.pow(logMAR)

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
