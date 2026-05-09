package studio.pocket.echoword.data.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration

class SchedulerSettingsTest {
    @Test
    fun `defaults map to scheduler config`() {
        val settings = SchedulerSettings(
            collectionCreatedAtEpochSeconds = 123,
            collectionTimezoneId = "Asia/Shanghai",
        )

        val config = settings.toSchedulerConfig()

        assertEquals(123, config.collectionCreatedAtEpochSeconds)
        assertEquals("Asia/Shanghai", config.collectionTimezoneId)
        assertEquals(4, config.rolloverHour)
        assertEquals(20, config.newPerDay)
        assertEquals(200, config.reviewsPerDay)
        assertEquals(0.9, config.desiredRetention, 0.0)
        assertTrue(config.sameWordBuryEnabled)
        assertEquals(1_200, config.learnAheadSeconds)
        assertEquals(listOf(Duration.ofMinutes(1), Duration.ofMinutes(10)), config.learningSteps.newSteps)
        assertEquals(listOf(Duration.ofMinutes(10)), config.learningSteps.relearnSteps)
    }
}
