package com.bhrikuty.sightscope.core.testengine

import kotlin.math.abs

enum class ConfidenceLevel(val label: String) {
    HIGH("High confidence"),
    MEDIUM("Moderate confidence"),
    LOW("Low confidence")
}

data class StaircaseConfig(
    val startLevel: Double,
    val stepSize: Double,
    val minLevel: Double,
    val maxLevel: Double,
    val reversalsToTerminate: Int = 4,
    val maxTrials: Int = 14,
    val reversalsUsedForThreshold: Int = 4,
    val harderIsLower: Boolean = true
)

class Staircase(val config: StaircaseConfig) {
    var level: Double = config.startLevel
        private set
    private var correctStreak: Int = 0
    private var lastDirection: Int? = null
    var trialCount: Int = 0
        private set
    val reversalLevels = mutableListOf<Double>()

    val isDone: Boolean
        get() = reversalLevels.size >= config.reversalsToTerminate || trialCount >= config.maxTrials

    fun recordResponse(correct: Boolean) {
        trialCount++
        if (correct) {
            correctStreak++
            if (correctStreak >= 2) {
                step(harder = true)
                correctStreak = 0
            }
        } else {
            step(harder = false)
            correctStreak = 0
        }
    }

    private fun step(harder: Boolean) {
        val direction = if (harder) -1 else 1
        if (lastDirection != null && lastDirection != direction) {
            reversalLevels.add(level)
        }
        lastDirection = direction
        val signedStep = if (config.harderIsLower) {
            if (harder) -config.stepSize else config.stepSize
        } else {
            if (harder) config.stepSize else -config.stepSize
        }
        level = (level + signedStep).coerceIn(config.minLevel, config.maxLevel)
    }

    val threshold: Double
        get() {
            if (reversalLevels.isEmpty()) return level
            val n = config.reversalsUsedForThreshold.coerceIn(1, reversalLevels.size)
            val tail = reversalLevels.takeLast(n)
            return tail.average()
        }
}

enum class TrendDirection(val label: String) {
    HIGHER("Higher than baseline"),
    LOWER("Lower than baseline"),
    STABLE("Consistent with baseline"),
    INSUFFICIENT_DATA("Need 2+ sessions")
}

data class TestResultSummary(
    val id: Long,
    val testId: String,
    val title: String,
    val score: Double,
    val formattedValue: String,
    val unit: String,
    val confidence: ConfidenceLevel,
    val note: String,
    val timestampMs: Long
)

data class TrendSummary(
    val testId: String,
    val title: String,
    val baseline: TestResultSummary,
    val current: TestResultSummary,
    val sampleCount: Int,
    val direction: TrendDirection
)

object TrendCalculator {
    fun summarize(testId: String, results: List<TestResultSummary>): TrendSummary? {
        if (results.isEmpty()) return null
        val sorted = results.sortedBy { it.timestampMs }
        val baseline = sorted.first()
        val current = sorted.last()
        val direction = if (sorted.size < 2) {
            TrendDirection.INSUFFICIENT_DATA
        } else {
            val diff = current.score - baseline.score
            val tolerance = maxOf(abs(baseline.score) * 0.05, 0.01)
            when {
                abs(diff) <= tolerance -> TrendDirection.STABLE
                diff > 0 -> TrendDirection.HIGHER
                else -> TrendDirection.LOWER
            }
        }
        return TrendSummary(
            testId = testId,
            title = current.title,
            baseline = baseline,
            current = current,
            sampleCount = sorted.size,
            direction = direction
        )
    }
}
