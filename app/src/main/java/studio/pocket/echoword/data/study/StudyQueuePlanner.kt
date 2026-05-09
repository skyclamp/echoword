package studio.pocket.echoword.data.study

import studio.pocket.echoword.data.repository.QueuedCard
import studio.pocket.echoword.scheduler.SchedulerConfig

class StudyQueuePlanner {
    fun plan(
        intradayLearning: List<QueuedCard>,
        dayLearning: List<QueuedCard>,
        reviews: List<QueuedCard>,
        newCards: List<QueuedCard>,
        config: SchedulerConfig,
    ): List<QueuedCard> {
        val ordered = intradayLearning + dayLearning + reviews + newCards
        if (!config.sameWordBuryEnabled) {
            return ordered
        }
        val seenWordIds = mutableSetOf<Long>()
        return ordered.filter { queued ->
            seenWordIds.add(queued.wordId)
        }
    }
}
