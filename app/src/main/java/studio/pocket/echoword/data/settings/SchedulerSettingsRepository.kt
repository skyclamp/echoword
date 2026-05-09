package studio.pocket.echoword.data.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import studio.pocket.echoword.scheduler.SchedulerClock
import studio.pocket.echoword.scheduler.SystemSchedulerClock
import java.time.ZoneId

val Context.schedulerSettingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "scheduler_settings",
)

class SchedulerSettingsRepository(
    private val dataStore: DataStore<Preferences>,
    private val clock: SchedulerClock = SystemSchedulerClock(),
    private val timezoneIdProvider: () -> String = { ZoneId.systemDefault().id },
) {
    constructor(
        context: Context,
        clock: SchedulerClock = SystemSchedulerClock(),
        timezoneIdProvider: () -> String = { ZoneId.systemDefault().id },
    ) : this(
        dataStore = context.schedulerSettingsDataStore,
        clock = clock,
        timezoneIdProvider = timezoneIdProvider,
    )

    val settings: Flow<SchedulerSettings> = dataStore.data.map { preferences ->
        preferences.toSchedulerSettings(
            defaultCreatedAt = clock.nowEpochSeconds(),
            defaultTimezoneId = timezoneIdProvider(),
        )
    }

    val schedulerConfig = settings.map { it.toSchedulerConfig() }

    suspend fun initializeDefaults() {
        val now = clock.nowEpochSeconds()
        val timezoneId = timezoneIdProvider()
        dataStore.edit { preferences ->
            if (preferences[Keys.CollectionCreatedAt] == null) {
                preferences[Keys.CollectionCreatedAt] = now
            }
            if (preferences[Keys.CollectionTimezone] == null) {
                preferences[Keys.CollectionTimezone] = timezoneId
            }
            preferences.putIfAbsent(Keys.RolloverHour, SchedulerSettings.DEFAULT_ROLLOVER_HOUR)
            preferences.putIfAbsent(Keys.NewPerDay, SchedulerSettings.DEFAULT_NEW_PER_DAY)
            preferences.putIfAbsent(Keys.ReviewsPerDay, SchedulerSettings.DEFAULT_REVIEWS_PER_DAY)
            preferences.putIfAbsent(Keys.DesiredRetention, SchedulerSettings.DEFAULT_DESIRED_RETENTION)
            preferences.putIfAbsent(Keys.SameWordBuryEnabled, SchedulerSettings.DEFAULT_SAME_WORD_BURY_ENABLED)
            preferences.putIfAbsent(Keys.LearnAheadSeconds, SchedulerSettings.DEFAULT_LEARN_AHEAD_SECONDS)
        }
    }

    suspend fun updateDailyLimits(
        newPerDay: Int,
        reviewsPerDay: Int,
    ) {
        require(newPerDay >= 0) { "newPerDay must be non-negative" }
        require(reviewsPerDay >= 0) { "reviewsPerDay must be non-negative" }
        dataStore.edit { preferences ->
            preferences[Keys.NewPerDay] = newPerDay
            preferences[Keys.ReviewsPerDay] = reviewsPerDay
        }
    }

    suspend fun updateDesiredRetention(desiredRetention: Double) {
        require(desiredRetention in 0.7..0.99) { "desiredRetention must be in 0.7..0.99" }
        dataStore.edit { preferences ->
            preferences[Keys.DesiredRetention] = desiredRetention
        }
    }

    suspend fun updateSameWordBuryEnabled(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[Keys.SameWordBuryEnabled] = enabled
        }
    }

    suspend fun updateLearnAheadSeconds(learnAheadSeconds: Long) {
        require(learnAheadSeconds >= 0) { "learnAheadSeconds must be non-negative" }
        dataStore.edit { preferences ->
            preferences[Keys.LearnAheadSeconds] = learnAheadSeconds
        }
    }

    private fun Preferences.toSchedulerSettings(
        defaultCreatedAt: Long,
        defaultTimezoneId: String,
    ): SchedulerSettings = SchedulerSettings(
        collectionCreatedAtEpochSeconds = this[Keys.CollectionCreatedAt] ?: defaultCreatedAt,
        collectionTimezoneId = this[Keys.CollectionTimezone] ?: defaultTimezoneId,
        rolloverHour = this[Keys.RolloverHour] ?: SchedulerSettings.DEFAULT_ROLLOVER_HOUR,
        newPerDay = this[Keys.NewPerDay] ?: SchedulerSettings.DEFAULT_NEW_PER_DAY,
        reviewsPerDay = this[Keys.ReviewsPerDay] ?: SchedulerSettings.DEFAULT_REVIEWS_PER_DAY,
        desiredRetention = this[Keys.DesiredRetention] ?: SchedulerSettings.DEFAULT_DESIRED_RETENTION,
        sameWordBuryEnabled = this[Keys.SameWordBuryEnabled]
            ?: SchedulerSettings.DEFAULT_SAME_WORD_BURY_ENABLED,
        learnAheadSeconds = this[Keys.LearnAheadSeconds] ?: SchedulerSettings.DEFAULT_LEARN_AHEAD_SECONDS,
    )

    private fun <T> MutablePreferences.putIfAbsent(
        key: Preferences.Key<T>,
        value: T,
    ) {
        if (this[key] == null) {
            this[key] = value
        }
    }

    private object Keys {
        val CollectionCreatedAt = longPreferencesKey("collection_created_at_epoch_seconds")
        val CollectionTimezone = stringPreferencesKey("collection_timezone_id")
        val RolloverHour = intPreferencesKey("rollover_hour")
        val NewPerDay = intPreferencesKey("new_per_day")
        val ReviewsPerDay = intPreferencesKey("reviews_per_day")
        val DesiredRetention = doublePreferencesKey("desired_retention")
        val SameWordBuryEnabled = booleanPreferencesKey("same_word_bury_enabled")
        val LearnAheadSeconds = longPreferencesKey("learn_ahead_seconds")
    }
}
