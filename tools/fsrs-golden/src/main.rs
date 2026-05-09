use fsrs::{current_retrievability, MemoryState, DEFAULT_PARAMETERS, FSRS};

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
    ];

    println!("package studio.pocket.echoword.scheduler.fixtures");
    println!();
    println!("internal object FsrsGoldenFixtures {{");
    println!("    const val TOLERANCE: Double = 1e-5");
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
    let retrievability = current_retrievability(
        MemoryState {
            stability: 10.0,
            difficulty: 5.0,
        },
        10.0,
        fsrs::FSRS6_DEFAULT_DECAY,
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
