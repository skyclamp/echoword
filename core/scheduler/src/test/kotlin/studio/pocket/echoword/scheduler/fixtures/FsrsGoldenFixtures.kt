package studio.pocket.echoword.scheduler.fixtures

internal object FsrsGoldenFixtures {
    const val TOLERANCE: Double = 1e-4

    val defaultParameters: DoubleArray = doubleArrayOf(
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
    )

    val cases: List<FsrsGoldenCase> = listOf(
        FsrsGoldenCase(
            name = "firstReview",
            current = null,
            desiredRetention = 0.9,
            daysElapsed = 0,
            again = FsrsGoldenItemState(memory = FsrsGoldenMemory(stability = 0.212, difficulty = 6.4133), interval = 0.212),
            hard = FsrsGoldenItemState(memory = FsrsGoldenMemory(stability = 1.2931, difficulty = 5.1121707), interval = 1.2931),
            good = FsrsGoldenItemState(memory = FsrsGoldenMemory(stability = 2.3065, difficulty = 2.118104), interval = 2.3065),
            easy = FsrsGoldenItemState(memory = FsrsGoldenMemory(stability = 8.2956, difficulty = 1.0), interval = 8.2956),
        ),
        FsrsGoldenCase(
            name = "reviewAfterFiveDays",
            current = FsrsGoldenMemory(stability = 3.0, difficulty = 6.0),
            desiredRetention = 0.9,
            daysElapsed = 5,
            again = FsrsGoldenItemState(memory = FsrsGoldenMemory(stability = 0.73451513, difficulty = 8.670456), interval = 0.73451513),
            hard = FsrsGoldenItemState(memory = FsrsGoldenMemory(stability = 8.703085, difficulty = 7.329842), interval = 8.703085),
            good = FsrsGoldenItemState(memory = FsrsGoldenMemory(stability = 12.483012, difficulty = 5.9892282), interval = 12.483012),
            easy = FsrsGoldenItemState(memory = FsrsGoldenMemory(stability = 20.760735, difficulty = 4.648615), interval = 20.760735),
        ),
        FsrsGoldenCase(
            name = "sameDayReview",
            current = FsrsGoldenMemory(stability = 2.0, difficulty = 5.5),
            desiredRetention = 0.9,
            daysElapsed = 0,
            again = FsrsGoldenItemState(memory = FsrsGoldenMemory(stability = 0.67842185, difficulty = 8.506108), interval = 0.67842185),
            hard = FsrsGoldenItemState(memory = FsrsGoldenMemory(stability = 1.1670907, difficulty = 6.9979186), interval = 1.1670907),
            good = FsrsGoldenItemState(memory = FsrsGoldenMemory(stability = 2.0077486, difficulty = 5.4897285), interval = 2.0077486),
            easy = FsrsGoldenItemState(memory = FsrsGoldenMemory(stability = 3.453935, difficulty = 3.9815383), interval = 3.453935),
        ),
        FsrsGoldenCase(
            name = "failureCapBinds",
            current = FsrsGoldenMemory(stability = 0.01, difficulty = 1.0),
            desiredRetention = 0.9,
            daysElapsed = 10,
            again = FsrsGoldenItemState(memory = FsrsGoldenMemory(stability = 0.00951728, difficulty = 7.0269895), interval = 0.00951728),
            hard = FsrsGoldenItemState(memory = FsrsGoldenMemory(stability = 0.5856497, difficulty = 4.0106087), interval = 0.5856497),
            good = FsrsGoldenItemState(memory = FsrsGoldenMemory(stability = 0.96718276, difficulty = 1.0), interval = 0.96718276),
            easy = FsrsGoldenItemState(memory = FsrsGoldenMemory(stability = 1.8027077, difficulty = 1.0), interval = 1.8027077),
        ),
        FsrsGoldenCase(
            name = "stabilityClampHigh",
            current = FsrsGoldenMemory(stability = 36000.0, difficulty = 1.0),
            desiredRetention = 0.9,
            daysElapsed = 10000,
            again = FsrsGoldenItemState(memory = FsrsGoldenMemory(stability = 23.269678, difficulty = 7.0269895), interval = 23.269678),
            hard = FsrsGoldenItemState(memory = FsrsGoldenMemory(stability = 36500.0, difficulty = 4.0106087), interval = 36500.0),
            good = FsrsGoldenItemState(memory = FsrsGoldenMemory(stability = 36500.0, difficulty = 1.0), interval = 36500.0),
            easy = FsrsGoldenItemState(memory = FsrsGoldenMemory(stability = 36500.0, difficulty = 1.0), interval = 36500.0),
        ),
        FsrsGoldenCase(
            name = "difficultyHighAgain",
            current = FsrsGoldenMemory(stability = 5.0, difficulty = 10.0),
            desiredRetention = 0.9,
            daysElapsed = 3,
            again = FsrsGoldenItemState(memory = FsrsGoldenMemory(stability = 0.8680388, difficulty = 9.985229), interval = 0.8680388),
            hard = FsrsGoldenItemState(memory = FsrsGoldenMemory(stability = 5.842437, difficulty = 9.985229), interval = 5.842437),
            good = FsrsGoldenItemState(memory = FsrsGoldenMemory(stability = 6.4007926, difficulty = 9.985229), interval = 6.4007926),
            easy = FsrsGoldenItemState(memory = FsrsGoldenMemory(stability = 7.6235447, difficulty = 9.985229), interval = 7.6235447),
        ),
        FsrsGoldenCase(
            name = "difficultyLowEasy",
            current = FsrsGoldenMemory(stability = 5.0, difficulty = 1.0),
            desiredRetention = 0.9,
            daysElapsed = 3,
            again = FsrsGoldenItemState(memory = FsrsGoldenMemory(stability = 0.9998598, difficulty = 7.0269895), interval = 0.99985975),
            hard = FsrsGoldenItemState(memory = FsrsGoldenMemory(stability = 13.424368, difficulty = 4.0106087), interval = 13.424368),
            good = FsrsGoldenItemState(memory = FsrsGoldenMemory(stability = 19.007927, difficulty = 1.0), interval = 19.007927),
            easy = FsrsGoldenItemState(memory = FsrsGoldenMemory(stability = 31.235447, difficulty = 1.0), interval = 31.235447),
        ),
    )

    val sequenceCases: List<FsrsGoldenSequenceCase> = listOf(
        FsrsGoldenSequenceCase(
            name = "mixedReviewSequence",
            reviews = listOf(
                FsrsGoldenReview(rating = 3, daysElapsed = 0),
                FsrsGoldenReview(rating = 3, daysElapsed = 1),
                FsrsGoldenReview(rating = 1, daysElapsed = 3),
                FsrsGoldenReview(rating = 4, daysElapsed = 0),
                FsrsGoldenReview(rating = 3, daysElapsed = 10),
            ),
            memory = FsrsGoldenMemory(stability = 13.108716, difficulty = 6.4947963),
        ),
    )

    val retrievabilityAtStability: Double = 0.9
}

internal data class FsrsGoldenCase(
    val name: String,
    val current: FsrsGoldenMemory?,
    val desiredRetention: Double,
    val daysElapsed: Int,
    val again: FsrsGoldenItemState,
    val hard: FsrsGoldenItemState,
    val good: FsrsGoldenItemState,
    val easy: FsrsGoldenItemState,
)

internal data class FsrsGoldenItemState(
    val memory: FsrsGoldenMemory,
    val interval: Double,
)

internal data class FsrsGoldenSequenceCase(
    val name: String,
    val reviews: List<FsrsGoldenReview>,
    val memory: FsrsGoldenMemory,
)

internal data class FsrsGoldenReview(
    val rating: Int,
    val daysElapsed: Int,
)

internal data class FsrsGoldenMemory(
    val stability: Double,
    val difficulty: Double,
)
