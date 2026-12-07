package com.bhrikuty.sightscope

import com.bhrikuty.sightscope.core.scientific.CalibrationMath
import com.bhrikuty.sightscope.core.scientific.CardReferenceEdge
import com.bhrikuty.sightscope.core.scientific.OptotypeSizing
import com.bhrikuty.sightscope.core.scientific.Units
import com.bhrikuty.sightscope.core.scientific.VisualAngle
import com.bhrikuty.sightscope.core.testengine.ConfidenceLevel
import com.bhrikuty.sightscope.core.testengine.Staircase
import com.bhrikuty.sightscope.core.testengine.StaircaseConfig
import com.bhrikuty.sightscope.core.testengine.TestResultSummary
import com.bhrikuty.sightscope.core.testengine.TrendCalculator
import com.bhrikuty.sightscope.core.testengine.TrendDirection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SightScopeUnitTests {

    @Test
    fun calibrationMath_creditCardPpiAndRoundTrip() {
        val ppiLong = CalibrationMath.ppiFromPhysicalEdge(
            measuredEdgePx = 1000.0,
            physicalEdgeMm = CalibrationMath.CREDIT_CARD_LONG_EDGE_MM
        )
        assertEquals(1000.0, CalibrationMath.mmToPixels(CalibrationMath.CREDIT_CARD_LONG_EDGE_MM, ppiLong), 1e-6)
        assertEquals(CalibrationMath.CREDIT_CARD_LONG_EDGE_MM, CalibrationMath.pixelsToMm(1000.0, ppiLong), 1e-6)

        val ppiShort = CalibrationMath.ppiFromPhysicalEdge(
            measuredEdgePx = 935.0,
            physicalEdgeMm = CalibrationMath.CREDIT_CARD_SHORT_EDGE_MM
        )
        assertEquals(440.0, ppiShort, 0.25)
        assertEquals(935.0, CalibrationMath.mmToPixels(CalibrationMath.CREDIT_CARD_SHORT_EDGE_MM, ppiShort), 1e-6)
    }

    @Test
    fun calibrationMath_defaultDisplayPpiPrefersValidHardwareAxes() {
        assertEquals(420.0, CalibrationMath.defaultDisplayPpi(418.0, 422.0, 480), 1e-6)
        assertEquals(418.0, CalibrationMath.defaultDisplayPpi(418.0, 0.0, 480), 1e-6)
        assertEquals(422.0, CalibrationMath.defaultDisplayPpi(20000.0, 422.0, 480), 1e-6)
        assertEquals(320.0, CalibrationMath.defaultDisplayPpi(0.0, 0.0, 320), 1e-6)
        assertEquals(160.0, CalibrationMath.defaultDisplayPpi(-1.0, 0.0, 0), 1e-6)
    }

    @Test
    fun calibrationMath_cardOutlinePreservesIsoAspectAndNeverOverflowsSlider() {
        // Portrait 1080x2400 phone at 440 PPI: 85.60 mm horizontal cannot fit, 53.98 mm vertical fits cleanly.
        val portraitEdge = CalibrationMath.recommendedCardEdge(
            maxWidthPx = 1032.0,
            maxHeightPx = 1500.0,
            ppi = 440.0
        )
        assertEquals(CardReferenceEdge.SHORT_EDGE, portraitEdge)
        assertFalse(CalibrationMath.canFitCard(1032.0, 1500.0, 440.0, CardReferenceEdge.LONG_EDGE))
        assertTrue(CalibrationMath.canFitCard(1032.0, 1500.0, 440.0, CardReferenceEdge.SHORT_EDGE))

        val portraitRange = CalibrationMath.calibrationSliderRangePx(1032.0, 1500.0, portraitEdge)
        val portraitMaxFit = CalibrationMath.maxFittingEdgePx(1032.0, 1500.0, portraitEdge)
        assertTrue(portraitRange.start < portraitRange.endInclusive)
        assertTrue(portraitRange.endInclusive <= portraitMaxFit.toFloat() + 1e-3f)

        val (wShort, hShort) = CalibrationMath.cardOutlineSizePx(935.0, CardReferenceEdge.SHORT_EDGE)
        assertEquals(
            CalibrationMath.CREDIT_CARD_LONG_EDGE_MM / CalibrationMath.CREDIT_CARD_SHORT_EDGE_MM,
            hShort / wShort,
            1e-6
        )

        // Landscape phone or tablet at 264 PPI: long edge fits and is preferred.
        val tabletEdge = CalibrationMath.recommendedCardEdge(
            maxWidthPx = 1800.0,
            maxHeightPx = 1100.0,
            ppi = 264.0
        )
        assertEquals(CardReferenceEdge.LONG_EDGE, tabletEdge)
        val (wLong, hLong) = CalibrationMath.cardOutlineSizePx(890.0, CardReferenceEdge.LONG_EDGE)
        assertEquals(
            CalibrationMath.CREDIT_CARD_SHORT_EDGE_MM / CalibrationMath.CREDIT_CARD_LONG_EDGE_MM,
            hLong / wLong,
            1e-6
        )
    }

    @Test
    fun optotypeSizing_nearAndDistanceRepresentableGeometry() {
        // At 440 PPI and 400 mm near vision, 0.0 logMAR (20/20) is ~10.1 px (> 5 px min)
        val near2020 = OptotypeSizing.geometry(logMAR = 0.0, viewingDistanceMm = 400.0, ppi = 440.0)
        assertTrue(near2020.heightPx > OptotypeSizing.MIN_REPRESENTABLE_HEIGHT_PX)
        assertEquals(5.0, near2020.heightPx / near2020.strokePx, 1e-6)

        val minLogMar = OptotypeSizing.minRepresentableLogMar(viewingDistanceMm = 400.0, ppi = 440.0)
        val minGeom = OptotypeSizing.geometry(logMAR = minLogMar, viewingDistanceMm = 400.0, ppi = 440.0)
        assertEquals(OptotypeSizing.MIN_REPRESENTABLE_HEIGHT_PX, minGeom.heightPx, 1e-6)
    }

    @Test
    fun optotypeSizing_fiveArcminutesAtLogMarZero() {
        val geom = OptotypeSizing.geometry(logMAR = 0.0, viewingDistanceMm = 2000.0, ppi = 400.0)
        assertEquals(1.0, geom.marArcmin, 1e-6)
        assertEquals(5.0, geom.heightArcmin, 1e-6)
        assertEquals(5.0, geom.heightMm / geom.strokeMm, 1e-4)
        val expectedMm = VisualAngle.sizeMm(2000.0, 5.0)
        assertEquals(expectedMm, geom.heightMm, 1e-6)
        assertEquals("20/20", OptotypeSizing.formatSnellenApprox(0.0))
    }

    @Test
    fun staircase_twoDownOneUpDeterministicReversals() {
        val s = Staircase(
            StaircaseConfig(
                startLevel = 0.5,
                stepSize = 0.1,
                minLevel = -0.3,
                maxLevel = 1.0,
                reversalsToTerminate = 2,
                maxTrials = 10
            )
        )
        s.recordResponse(true)
        assertEquals(0.5, s.level, 1e-6)
        s.recordResponse(true)
        assertEquals(0.4, s.level, 1e-6)
        s.recordResponse(false)
        assertEquals(0.5, s.level, 1e-6)
        assertEquals(1, s.reversalLevels.size)
        assertTrue(s.trialCount == 3)
    }

    @Test
    fun trendCalculator_separatesDimensionsAndDetectsStability() {
        val r1 = TestResultSummary(1, "visual_acuity", "Visual Acuity", 0.10, "0.10", "logMAR", ConfidenceLevel.HIGH, "", 100L)
        val r2 = TestResultSummary(2, "visual_acuity", "Visual Acuity", 0.10, "0.10", "logMAR", ConfidenceLevel.HIGH, "", 200L)
        val summary = TrendCalculator.summarize("visual_acuity", listOf(r2, r1))
        assertNotNull(summary)
        assertEquals(TrendDirection.STABLE, summary!!.direction)
        assertEquals(2, summary.sampleCount)
        assertEquals(100L, summary.baseline.timestampMs)
    }

    @Test
    fun units_conversionsMatchExactDefinitions() {
        assertEquals(25.4, Units.inchesToMm(1.0), 1e-6)
        assertEquals(60.0, Units.radiansToArcmin(Units.degreesToRadians(1.0)), 1e-6)
    }
}
