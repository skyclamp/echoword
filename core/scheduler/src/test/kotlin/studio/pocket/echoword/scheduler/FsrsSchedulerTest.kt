package studio.pocket.echoword.scheduler

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test
import studio.pocket.echoword.scheduler.fixtures.FsrsGoldenCase
import studio.pocket.echoword.scheduler.fixtures.FsrsGoldenFixtures
import studio.pocket.echoword.scheduler.fixtures.FsrsGoldenItemState
import studio.pocket.echoword.scheduler.fixtures.FsrsGoldenMemory
import studio.pocket.echoword.scheduler.fixtures.FsrsGoldenReview

class FsrsSchedulerTest {
    private val scheduler = FsrsScheduler()

    @Test
    fun `default parameters match FSRS crate`() {
        assertArrayEquals(
            FsrsGoldenFixtures.defaultParameters,
            FsrsParameters.Default.values,
            FsrsGoldenFixtures.TOLERANCE,
        )
    }

    @Test
    fun `next states match FSRS crate golden values`() {
        FsrsGoldenFixtures.cases.forEach { golden ->
            val actual = scheduler.nextStates(
                currentMemoryState = golden.current?.toMemoryState(),
                desiredRetention = golden.desiredRetention,
                daysElapsed = golden.daysElapsed,
            )

            assertItemState(golden, "again", golden.again, actual.again)
            assertItemState(golden, "hard", golden.hard, actual.hard)
            assertItemState(golden, "good", golden.good, actual.good)
            assertItemState(golden, "easy", golden.easy, actual.easy)
        }
    }

    @Test
    fun `retrievability at stability is desired retention baseline`() {
        val actual = scheduler.currentRetrievability(
            memoryState = MemoryState(
                stability = 10.0,
                difficulty = 5.0,
            ),
            daysElapsed = 10.0,
        )

        assertEquals(FsrsGoldenFixtures.retrievabilityAtStability, actual, FsrsGoldenFixtures.TOLERANCE)
    }

    @Test
    fun `review sequence matches FSRS crate golden values`() {
        FsrsGoldenFixtures.sequenceCases.forEach { golden ->
            val actual = golden.reviews.fold(null as MemoryState?) { state, review ->
                scheduler.step(
                    currentMemoryState = state,
                    rating = review.toRating(),
                    daysElapsed = review.daysElapsed,
                )
            }

            requireNotNull(actual)
            assertEquals(
                "${golden.name} stability",
                golden.memory.stability,
                actual.stability,
                FsrsGoldenFixtures.TOLERANCE,
            )
            assertEquals(
                "${golden.name} difficulty",
                golden.memory.difficulty,
                actual.difficulty,
                FsrsGoldenFixtures.TOLERANCE,
            )
        }
    }

    @Test
    fun `rejects invalid inputs`() {
        assertThrowsIllegalArgument { FsrsParameters(doubleArrayOf(1.0)) }
        assertThrowsIllegalArgument {
            FsrsParameters(DoubleArray(21) { 1.0 }.also { it[0] = Double.NaN })
        }
        assertThrowsIllegalArgument {
            scheduler.nextStates(
                currentMemoryState = null,
                desiredRetention = 0.5,
                daysElapsed = 0,
            )
        }
        assertThrowsIllegalArgument {
            scheduler.nextStates(
                currentMemoryState = null,
                desiredRetention = 0.9,
                daysElapsed = -1,
            )
        }
        assertThrowsIllegalArgument {
            scheduler.nextInterval(
                stability = 0.0,
                desiredRetention = 0.9,
            )
        }
    }

    private fun assertItemState(
        goldenCase: FsrsGoldenCase,
        ratingName: String,
        expected: FsrsGoldenItemState,
        actual: FsrsItemState,
    ) {
        assertEquals(
            "${goldenCase.name} $ratingName stability",
            expected.memory.stability,
            actual.memory.stability,
            FsrsGoldenFixtures.TOLERANCE,
        )
        assertEquals(
            "${goldenCase.name} $ratingName difficulty",
            expected.memory.difficulty,
            actual.memory.difficulty,
            FsrsGoldenFixtures.TOLERANCE,
        )
        assertEquals(
            "${goldenCase.name} $ratingName interval",
            expected.interval,
            actual.interval,
            FsrsGoldenFixtures.TOLERANCE,
        )
    }

    private fun FsrsGoldenMemory.toMemoryState(): MemoryState = MemoryState(
        stability = stability,
        difficulty = difficulty,
    )

    private fun FsrsGoldenReview.toRating(): Rating = Rating.entries.first { it.number == rating }

    private fun assertThrowsIllegalArgument(block: () -> Unit) {
        try {
            block()
        } catch (_: IllegalArgumentException) {
            return
        }
        throw AssertionError("Expected IllegalArgumentException")
    }
}
