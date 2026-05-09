use fsrs::{current_retrievability, FSRSItem, FSRSReview, MemoryState, DEFAULT_PARAMETERS, FSRS};

struct Case {
    name: &'static str,
    current: Option<MemoryState>,
    desired_retention: f32,
    days_elapsed: u32,
}

fn main() {
    let scheduler = FSRS::new(Some(&DEFAULT_PARAMETERS)).expect("default FSRS parameters");
    let cases = [
        Case {
            name: "firstReview",
            current: None,
            desired_retention: 0.9,
            days_elapsed: 0,
        },
        Case {
            name: "reviewAfterFiveDays",
            current: Some(MemoryState {
                stability: 3.0,
                difficulty: 6.0,
            }),
            desired_retention: 0.9,
            days_elapsed: 5,
        },
        Case {
            name: "sameDayReview",
            current: Some(MemoryState {
                stability: 2.0,
                difficulty: 5.5,
            }),
            desired_retention: 0.9,
            days_elapsed: 0,
        },
        Case {
            name: "failureCapBinds",
            current: Some(MemoryState {
                stability: 0.01,
                difficulty: 1.0,
            }),
            desired_retention: 0.9,
            days_elapsed: 10,
        },
        Case {
            name: "stabilityClampHigh",
            current: Some(MemoryState {
                stability: 36_000.0,
                difficulty: 1.0,
            }),
            desired_retention: 0.9,
            days_elapsed: 10_000,
        },
        Case {
            name: "difficultyHighAgain",
            current: Some(MemoryState {
                stability: 5.0,
                difficulty: 10.0,
            }),
            desired_retention: 0.9,
            days_elapsed: 3,
        },
        Case {
            name: "difficultyLowEasy",
            current: Some(MemoryState {
                stability: 5.0,
                difficulty: 1.0,
            }),
            desired_retention: 0.9,
            days_elapsed: 3,
        },
    ];
    let sequences = [(
        "mixedReviewSequence",
        vec![
            FSRSReview {
                rating: 3,
                delta_t: 0,
            },
            FSRSReview {
                rating: 3,
                delta_t: 1,
            },
            FSRSReview {
                rating: 1,
                delta_t: 3,
            },
            FSRSReview {
                rating: 4,
                delta_t: 0,
            },
            FSRSReview {
                rating: 3,
                delta_t: 10,
            },
        ],
    )];

    println!("package studio.pocket.echoword.scheduler.fixtures");
    println!();
    println!("internal object FsrsGoldenFixtures {{");
    println!("    const val TOLERANCE: Double = 1e-4");
    println!();
    println!("    val defaultParameters: DoubleArray = doubleArrayOf(");
    for parameter in DEFAULT_PARAMETERS {
        println!("        {parameter:?},");
    }
    println!("    )");
    println!();
    println!("    val cases: List<FsrsGoldenCase> = listOf(");
    for case in cases {
        let states = scheduler
            .next_states(case.current, case.desired_retention, case.days_elapsed)
            .expect(case.name);
        println!("        FsrsGoldenCase(");
        println!("            name = {:?},", case.name);
        match case.current {
            Some(memory) => println!(
                "            current = FsrsGoldenMemory(stability = {:?}, difficulty = {:?}),",
                memory.stability, memory.difficulty
            ),
            None => println!("            current = null,"),
        }
        println!("            desiredRetention = {:?},", case.desired_retention);
        println!("            daysElapsed = {},", case.days_elapsed);
        println!(
            "            again = {},",
            item_state("FsrsGoldenItemState", states.again)
        );
        println!(
            "            hard = {},",
            item_state("FsrsGoldenItemState", states.hard)
        );
        println!(
            "            good = {},",
            item_state("FsrsGoldenItemState", states.good)
        );
        println!(
            "            easy = {},",
            item_state("FsrsGoldenItemState", states.easy)
        );
        println!("        ),");
    }
    println!("    )");
    println!();
    println!("    val sequenceCases: List<FsrsGoldenSequenceCase> = listOf(");
    for (name, reviews) in sequences {
        let memory = scheduler
            .memory_state(
                FSRSItem {
                    reviews: reviews.clone(),
                },
                None,
            )
            .expect(name);
        println!("        FsrsGoldenSequenceCase(");
        println!("            name = {:?},", name);
        println!("            reviews = listOf(");
        for review in reviews {
            println!(
                "                FsrsGoldenReview(rating = {}, daysElapsed = {}),",
                review.rating, review.delta_t
            );
        }
        println!("            ),");
        println!(
            "            memory = FsrsGoldenMemory(stability = {:?}, difficulty = {:?}),",
            memory.stability, memory.difficulty
        );
        println!("        ),");
    }
    println!("    )");
    println!();
    let retrievability = current_retrievability(
        MemoryState {
            stability: 10.0,
            difficulty: 5.0,
        },
        10.0,
        DEFAULT_PARAMETERS[20],
    );
    println!(
        "    val retrievabilityAtStability: Double = {:?}",
        retrievability
    );
    println!("}}");
    println!();
    println!(
        "internal data class FsrsGoldenCase(
    val name: String,
    val current: FsrsGoldenMemory?,
    val desiredRetention: Double,
    val daysElapsed: Int,
    val again: FsrsGoldenItemState,
    val hard: FsrsGoldenItemState,
    val good: FsrsGoldenItemState,
    val easy: FsrsGoldenItemState,
)"
    );
    println!();
    println!(
        "internal data class FsrsGoldenItemState(
    val memory: FsrsGoldenMemory,
    val interval: Double,
)"
    );
    println!();
    println!(
        "internal data class FsrsGoldenSequenceCase(
    val name: String,
    val reviews: List<FsrsGoldenReview>,
    val memory: FsrsGoldenMemory,
)"
    );
    println!();
    println!(
        "internal data class FsrsGoldenReview(
    val rating: Int,
    val daysElapsed: Int,
)"
    );
    println!();
    println!(
        "internal data class FsrsGoldenMemory(
    val stability: Double,
    val difficulty: Double,
)"
    );
}

fn item_state(prefix: &str, state: fsrs::ItemState) -> String {
    format!(
        "{prefix}(memory = FsrsGoldenMemory(stability = {:?}, difficulty = {:?}), interval = {:?})",
        state.memory.stability, state.memory.difficulty, state.interval
    )
}
