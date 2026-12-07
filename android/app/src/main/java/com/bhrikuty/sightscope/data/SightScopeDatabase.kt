package com.bhrikuty.sightscope.data

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import android.util.DisplayMetrics
import androidx.core.app.NotificationCompat
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import com.bhrikuty.sightscope.R
import com.bhrikuty.sightscope.core.scientific.CalibrationMath
import com.bhrikuty.sightscope.core.scientific.CardReferenceEdge
import com.bhrikuty.sightscope.core.testengine.ConfidenceLevel
import com.bhrikuty.sightscope.core.testengine.TestResultSummary
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map

@Entity(tableName = "test_results")
data class TestResultEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val testId: String,
    val title: String,
    val score: Double,
    val formattedValue: String,
    val unit: String,
    val confidence: String,
    val note: String,
    val timestampMs: Long = System.currentTimeMillis()
) {
    fun toSummary(): TestResultSummary = TestResultSummary(
        id = id,
        testId = testId,
        title = title,
        score = score,
        formattedValue = formattedValue,
        unit = unit,
        confidence = ConfidenceLevel.entries.find { it.name == confidence } ?: ConfidenceLevel.MEDIUM,
        note = note,
        timestampMs = timestampMs
    )
}

@Dao
interface TestResultDao {
    @Query("SELECT * FROM test_results ORDER BY timestampMs DESC")
    fun observeAll(): Flow<List<TestResultEntity>>

    @Insert
    suspend fun insert(entity: TestResultEntity): Long

    @Query("DELETE FROM test_results")
    suspend fun clearAll()
}

@Database(entities = [TestResultEntity::class], version = 1, exportSchema = false)
abstract class SightScopeDatabase : RoomDatabase() {
    abstract fun testResultDao(): TestResultDao

    companion object {
        @Volatile
        private var instance: SightScopeDatabase? = null

        fun getInstance(context: Context): SightScopeDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    SightScopeDatabase::class.java,
                    "sightscope.db"
                ).build().also { instance = it }
            }
        }
    }
}

class SightScopeRepository(private val dao: TestResultDao) {
    fun observeHistory(): Flow<List<TestResultSummary>> =
        dao.observeAll().map { list -> list.map { it.toSummary() } }

    suspend fun saveResult(
        testId: String,
        title: String,
        score: Double,
        formattedValue: String,
        unit: String,
        confidence: ConfidenceLevel,
        note: String
    ) {
        dao.insert(
            TestResultEntity(
                testId = testId,
                title = title,
                score = score,
                formattedValue = formattedValue,
                unit = unit,
                confidence = confidence.name,
                note = note
            )
        )
    }

    suspend fun clearAll() = dao.clearAll()
}

class SightScopePrefs(context: Context) {
    private val prefs = context.getSharedPreferences("sightscope_prefs", Context.MODE_PRIVATE)
    private val _calibratedPpiFlow = MutableStateFlow(prefs.getFloat("calibrated_ppi", 0f))
    val calibratedPpiFlow: StateFlow<Float> = _calibratedPpiFlow.asStateFlow()

    var disclaimerAccepted: Boolean
        get() = prefs.getBoolean("disclaimer_accepted", false)
        set(value) = prefs.edit().putBoolean("disclaimer_accepted", value).apply()

    var calibratedPpi: Float
        get() = prefs.getFloat("calibrated_ppi", 0f)
        set(value) {
            val sanitized = if (CalibrationMath.isValidPpi(value.toDouble())) value else 0f
            prefs.edit().putFloat("calibrated_ppi", sanitized).apply()
            _calibratedPpiFlow.value = sanitized
        }

    var calibrationEdge: CardReferenceEdge?
        get() = prefs.getString("calibration_edge", null)
            ?.let { saved -> CardReferenceEdge.entries.find { it.name == saved } }
        set(value) {
            if (value == null) {
                prefs.edit().remove("calibration_edge").apply()
            } else {
                prefs.edit().putString("calibration_edge", value.name).apply()
            }
        }

    var isCalibrated: Boolean
        get() = CalibrationMath.isValidPpi(calibratedPpi.toDouble())
        set(_) {}

    fun saveCalibration(ppi: Float, edge: CardReferenceEdge) {
        val sanitized = ppi.takeIf { CalibrationMath.isValidPpi(it.toDouble()) } ?: return
        prefs.edit()
            .putFloat("calibrated_ppi", sanitized)
            .putString("calibration_edge", edge.name)
            .apply()
        _calibratedPpiFlow.value = sanitized
    }

    fun clearCalibration() {
        prefs.edit()
            .putFloat("calibrated_ppi", 0f)
            .remove("calibration_edge")
            .apply()
        _calibratedPpiFlow.value = 0f
    }

    var reminderEnabled: Boolean
        get() = prefs.getBoolean("wellness_reminder", false)
        set(value) = prefs.edit().putBoolean("wellness_reminder", value).apply()

    var reminderMinutes: Int
        get() = prefs.getInt("wellness_minutes", 20)
        set(value) = prefs.edit().putInt("wellness_minutes", value).apply()

    fun effectivePpi(defaultDensityDpi: Int): Double {
        return if (isCalibrated) calibratedPpi.toDouble() else defaultDensityDpi.toDouble()
    }

    fun effectivePpi(metrics: DisplayMetrics): Double {
        if (isCalibrated) return calibratedPpi.toDouble()
        return CalibrationMath.defaultDisplayPpi(
            xdpi = metrics.xdpi.toDouble(),
            ydpi = metrics.ydpi.toDouble(),
            densityDpi = metrics.densityDpi
        )
    }
}

object EyeWellnessNotifier {
    private const val CHANNEL_ID = "sightscope_eye_wellness"

    fun sendBreakReminder(context: Context) {
        val mgr = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val ch = NotificationChannel(
                CHANNEL_ID,
                "Eye Wellness Reminders",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "20-20-20 visual break reminders"
            }
            mgr.createNotificationChannel(ch)
        }
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("20-20-20 Visual Break")
            .setContentText("Look at something 20 feet (6 m) away for 20 seconds to relax eye focus.")
            .setAutoCancel(true)
            .build()
        mgr.notify(2020, notification)
    }
}
