package studio.pocket.echoword.scheduler

import java.time.LocalDateTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Test

class SchedulerTimingCalculatorTest {
    private val zone = ZoneId.of("Asia/Shanghai")
    private val calculator = SchedulerTimingCalculator()

    @Test
    fun `before rollover belongs to previous scheduler day`() {
        val config = config(createdAt = localEpochSeconds("2026-05-09T03:30:00"))

        val timing = calculator.timingFor(
            config = config,
            nowEpochSeconds = localEpochSeconds("2026-05-09T03:59:00"),
        )

        assertEquals(0, timing.daysElapsed)
        assertEquals(localEpochSeconds("2026-05-09T04:00:00"), timing.nextDayAtEpochSeconds)
    }

    @Test
    fun `after rollover advances scheduler day`() {
        val config = config(createdAt = localEpochSeconds("2026-05-09T03:30:00"))

        val timing = calculator.timingFor(
            config = config,
            nowEpochSeconds = localEpochSeconds("2026-05-09T04:00:00"),
        )

        assertEquals(1, timing.daysElapsed)
        assertEquals(localEpochSeconds("2026-05-10T04:00:00"), timing.nextDayAtEpochSeconds)
    }

    @Test
    fun `days elapsed uses collection timezone`() {
        val config = config(createdAt = localEpochSeconds("2026-05-09T10:00:00"))

        val timing = calculator.timingFor(
            config = config,
            nowEpochSeconds = localEpochSeconds("2026-05-12T05:00:00"),
        )

        assertEquals(3, timing.daysElapsed)
    }

    private fun config(createdAt: Long) = SchedulerConfig(
        collectionCreatedAtEpochSeconds = createdAt,
        collectionTimezoneId = zone.id,
    )

    private fun localEpochSeconds(value: String): Long = LocalDateTime
        .parse(value)
        .atZone(zone)
        .toEpochSeconds()
}
