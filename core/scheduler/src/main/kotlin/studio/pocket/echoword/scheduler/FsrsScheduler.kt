package studio.pocket.echoword.scheduler

import kotlin.math.exp
import kotlin.math.pow

data class FsrsParameters(
    val values: DoubleArray,
) {
    init {
        require(values.size == PARAMETER_COUNT) { "FSRS requires $PARAMETER_COUNT parameters" }
        require(values.all { it.isFinite() }) { "FSRS parameters must be finite" }
    }

    operator fun get(index: Int): Double = values[index]

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is FsrsParameters) return false
        return values.contentEquals(other.values)
    }

    override fun hashCode(): Int = values.contentHashCode()

    companion object {
        private const val PARAMETER_COUNT = 21

        val Default = FsrsParameters(
            doubleArrayOf(
                0.212,
                1.2931,
                2.3065,
                8.2956,
                6.4133,
                0.8334,
                3.0194,
                0.001,
                1.8722,
                0.1666,
                0.796,
                1.4835,
                0.0614,
                0.2629,
                1.6483,
                0.6014,
                1.8729,
                0.5425,
                0.0912,
                0.0658,
                0.1542,
            ),
        )
    }
}

data class FsrsItemState(
    val memory: MemoryState,
    val interval: Double,
)

data class FsrsNextStates(
    val again: FsrsItemState,
    val hard: FsrsItemState,
    val good: FsrsItemState,
    val easy: FsrsItemState,
) {
    operator fun get(rating: Rating): FsrsItemState = when (rating) {
        Rating.Again -> again
        Rating.Hard -> hard
        Rating.Good -> good
        Rating.Easy -> easy
    }
}

class FsrsScheduler(
    private val parameters: FsrsParameters = FsrsParameters.Default,
) {
    fun nextStates(
        currentMemoryState: MemoryState?,
        desiredRetention: Double,
        daysElapsed: Int,
    ): FsrsNextStates {
        require(desiredRetention in 0.7..0.99) { "desiredRetention must be in 0.7..0.99" }
        require(daysElapsed >= 0) { "daysElapsed must be non-negative" }

        return FsrsNextStates(
            again = itemState(currentMemoryState, desiredRetention, daysElapsed, Rating.Again),
            hard = itemState(currentMemoryState, desiredRetention, daysElapsed, Rating.Hard),
            good = itemState(currentMemoryState, desiredRetention, daysElapsed, Rating.Good),
            easy = itemState(currentMemoryState, desiredRetention, daysElapsed, Rating.Easy),
        )
    }

    fun currentRetrievability(
        memoryState: MemoryState,
        daysElapsed: Double,
    ): Double {
        require(daysElapsed >= 0.0) { "daysElapsed must be non-negative" }
        val factor = forgettingCurveFactor()
        return (1.0 + daysElapsed / memoryState.stability * factor).pow(-parameters[20])
    }

    fun nextInterval(
        stability: Double,
        desiredRetention: Double,
    ): Double {
        require(stability > 0.0) { "stability must be positive" }
        require(desiredRetention in 0.7..0.99) { "desiredRetention must be in 0.7..0.99" }
        val factor = forgettingCurveFactor()
        return stability / factor * (desiredRetention.pow(1.0 / -parameters[20]) - 1.0)
    }

    fun step(
        currentMemoryState: MemoryState?,
        rating: Rating,
        daysElapsed: Int,
    ): MemoryState {
        require(daysElapsed >= 0) { "daysElapsed must be non-negative" }
        return if (currentMemoryState == null) {
            MemoryState(
                stability = initStability(rating).coerceIn(S_MIN, S_MAX),
                difficulty = initDifficulty(rating).coerceIn(D_MIN, D_MAX),
            )
        } else {
            val retrievability = currentRetrievability(
                memoryState = currentMemoryState,
                daysElapsed = daysElapsed.toDouble(),
            )
            val stabilityAfterSuccess = stabilityAfterSuccess(
                lastStability = currentMemoryState.stability,
                lastDifficulty = currentMemoryState.difficulty,
                retrievability = retrievability,
                rating = rating,
            )
            val stabilityAfterFailure = stabilityAfterFailure(
                lastStability = currentMemoryState.stability,
                lastDifficulty = currentMemoryState.difficulty,
                retrievability = retrievability,
            )
            val shortTermStability = stabilityShortTerm(
                lastStability = currentMemoryState.stability,
                rating = rating,
            )
            val nextStability = when {
                daysElapsed == 0 -> shortTermStability
                rating == Rating.Again -> stabilityAfterFailure
                else -> stabilityAfterSuccess
            }.coerceIn(S_MIN, S_MAX)

            val nextDifficulty = meanReversion(
                nextDifficulty(
                    difficulty = currentMemoryState.difficulty,
                    rating = rating,
                ),
            ).coerceIn(D_MIN, D_MAX)

            MemoryState(
                stability = nextStability,
                difficulty = nextDifficulty,
            )
        }
    }

    private fun itemState(
        currentMemoryState: MemoryState?,
        desiredRetention: Double,
        daysElapsed: Int,
        rating: Rating,
    ): FsrsItemState {
        val memory = step(
            currentMemoryState = currentMemoryState,
            rating = rating,
            daysElapsed = daysElapsed,
        )
        return FsrsItemState(
            memory = memory,
            interval = nextInterval(
                stability = memory.stability,
                desiredRetention = desiredRetention,
            ),
        )
    }

    private fun forgettingCurveFactor(): Double = 0.9.pow(1.0 / -parameters[20]) - 1.0

    private fun initStability(rating: Rating): Double = parameters[rating.number - 1]

    private fun initDifficulty(rating: Rating): Double =
        parameters[4] - exp(parameters[5] * (rating.number - 1)) + 1.0

    private fun stabilityAfterSuccess(
        lastStability: Double,
        lastDifficulty: Double,
        retrievability: Double,
        rating: Rating,
    ): Double {
        val hardPenalty = if (rating == Rating.Hard) parameters[15] else 1.0
        val easyBonus = if (rating == Rating.Easy) parameters[16] else 1.0
        return lastStability * (
            exp(parameters[8]) *
                (11.0 - lastDifficulty) *
                lastStability.pow(-parameters[9]) *
                (exp((1.0 - retrievability) * parameters[10]) - 1.0) *
                hardPenalty *
                easyBonus +
                1.0
            )
    }

    private fun stabilityAfterFailure(
        lastStability: Double,
        lastDifficulty: Double,
        retrievability: Double,
    ): Double {
        val nextStability = parameters[11] *
            lastDifficulty.pow(-parameters[12]) *
            ((lastStability + 1.0).pow(parameters[13]) - 1.0) *
            exp((1.0 - retrievability) * parameters[14])
        val minimumStability = lastStability / exp(parameters[17] * parameters[18])
        return minOf(nextStability, minimumStability)
    }

    private fun stabilityShortTerm(
        lastStability: Double,
        rating: Rating,
    ): Double {
        val sinc = exp(parameters[17] * (rating.number - 3.0 + parameters[18])) *
            lastStability.pow(-parameters[19])
        val adjustedSinc = if (rating.number >= 3) {
            maxOf(sinc, 1.0)
        } else {
            sinc
        }
        return lastStability * adjustedSinc
    }

    private fun nextDifficulty(
        difficulty: Double,
        rating: Rating,
    ): Double {
        val deltaDifficulty = -parameters[6] * (rating.number - 3.0)
        val linearDamping = (10.0 - difficulty) * deltaDifficulty / 9.0
        return difficulty + linearDamping
    }

    private fun meanReversion(newDifficulty: Double): Double =
        parameters[7] * (initDifficulty(Rating.Easy) - newDifficulty) + newDifficulty

    private companion object {
        private const val S_MIN = 0.001
        private const val S_MAX = 36_500.0
        private const val D_MIN = 1.0
        private const val D_MAX = 10.0
    }
}
