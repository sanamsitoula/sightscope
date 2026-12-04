package com.bhrikuty.sightscope

import com.bhrikuty.sightscope.core.scientific.CalibrationMath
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
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SightScopeUnitTests {

    @Test
    fun calibrationMath_creditCardPpiAndRoundTrip() {
        val ppi = CalibrationMath.ppiFromPhysicalEdge(
            measuredEdgePx = 1000.0,
            physicalEdgeMm = CalibrationMath.CREDIT_CARD_LONG_EDGE_MM
        )
        assertEquals(1000.0, CalibrationMath.mmToPixels(CalibrationMath.CREDIT_CARD_LONG_EDGE_MM, ppi), 1e-6)
        assertEquals(CalibrationMath.CREDIT_CARD_LONG_EDGE_MM, CalibrationMath.pixelsToMm(1000.0, ppi), 1e-6)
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
