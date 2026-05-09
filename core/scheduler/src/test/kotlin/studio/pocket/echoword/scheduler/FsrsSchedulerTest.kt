package studio.pocket.echoword.scheduler

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test
import studio.pocket.echoword.scheduler.fixtures.FsrsGoldenCase
import studio.pocket.echoword.scheduler.fixtures.FsrsGoldenFixtures
import studio.pocket.echoword.scheduler.fixtures.FsrsGoldenItemState
import studio.pocket.echoword.scheduler.fixtures.FsrsGoldenMemory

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
}
