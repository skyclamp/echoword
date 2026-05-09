package studio.pocket.echoword.scheduler

import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit

interface SchedulerClock {
    fun nowEpochSeconds(): Long
}

class SystemSchedulerClock : SchedulerClock {
    override fun nowEpochSeconds(): Long = Instant.now().epochSecond
}

class FixedSchedulerClock(
    private val epochSeconds: Long,
) : SchedulerClock {
    override fun nowEpochSeconds(): Long = epochSeconds
}

data class SchedulerTiming(
    val nowEpochSeconds: Long,
    val daysElapsed: Int,
    val nextDayAtEpochSeconds: Long,
)

class SchedulerTimingCalculator {
    fun timingFor(
        config: SchedulerConfig,
        nowEpochSeconds: Long,
    ): SchedulerTiming {
        val zone = ZoneId.of(config.collectionTimezoneId)
        val createdDay = schedulerDate(
            epochSeconds = config.collectionCreatedAtEpochSeconds,
            zone = zone,
            rolloverHour = config.rolloverHour,
        )
        val currentDay = schedulerDate(
            epochSeconds = nowEpochSeconds,
            zone = zone,
            rolloverHour = config.rolloverHour,
        )
        val daysElapsed = ChronoUnit.DAYS.between(createdDay, currentDay).toInt()

        return SchedulerTiming(
            nowEpochSeconds = nowEpochSeconds,
            daysElapsed = daysElapsed.coerceAtLeast(0),
            nextDayAtEpochSeconds = nextRolloverEpochSeconds(
                nowEpochSeconds = nowEpochSeconds,
                zone = zone,
                rolloverHour = config.rolloverHour,
            ),
        )
    }

    private fun schedulerDate(
        epochSeconds: Long,
        zone: ZoneId,
        rolloverHour: Int,
    ) = Instant
        .ofEpochSecond(epochSeconds)
        .atZone(zone)
        .let { zonedDateTime ->
            val rolloverTime = LocalTime.of(rolloverHour, 0)
            if (zonedDateTime.toLocalTime().isBefore(rolloverTime)) {
                zonedDateTime.toLocalDate().minusDays(1)
            } else {
                zonedDateTime.toLocalDate()
            }
        }

    private fun nextRolloverEpochSeconds(
        nowEpochSeconds: Long,
        zone: ZoneId,
        rolloverHour: Int,
    ): Long {
        val now = Instant.ofEpochSecond(nowEpochSeconds).atZone(zone)
        val rolloverToday = now
            .toLocalDate()
            .atTime(rolloverHour, 0)
            .atZone(zone)
        val nextRollover = if (rolloverToday.toInstant().isAfter(now.toInstant())) {
            rolloverToday
        } else {
            rolloverToday.plusDays(1)
        }
        return nextRollover.toEpochSecond()
    }
}

fun ZonedDateTime.toEpochSeconds(): Long = toInstant().epochSecond
