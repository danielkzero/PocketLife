package com.danikzero.pocketlife.engine

import java.util.UUID
import kotlin.math.abs

enum class ExplorationStatus { WAITING, CLUE, READY }

data class ExplorationState(
    val progress: Int,
    val target: Int,
    val success: Boolean,
    val clueSent: Boolean = false,
    val status: ExplorationStatus = ExplorationStatus.WAITING,
    val encounterId: String? = null,
    val lootId: String? = null,
    val pendingSteps: Long = 0,
)

data class ExplorationUpdate(
    val state: ExplorationState,
    val newClues: Int = 0,
    val newEncounters: Int = 0,
)

object ExplorationRules {
    private const val CLUE_PERCENT = 80
    private const val MAX_STEPS_PER_CALL = 1_000_000L

    fun begin(random: RandomSource): ExplorationState = ExplorationState(
        progress = 0,
        target = random.nextInt(4501) + 500,
        success = random.nextInt(100) < 70,
    )

    fun addSteps(state: ExplorationState, delta: Long, random: RandomSource): ExplorationUpdate {
        if (delta <= 0 && state.pendingSteps == 0L) return ExplorationUpdate(state)
        var current = if (delta > 0) state.copy(pendingSteps = (state.pendingSteps + delta).coerceAtMost(Long.MAX_VALUE / 2)) else state
        var remaining = minOf(current.pendingSteps, MAX_STEPS_PER_CALL)
        current = current.copy(pendingSteps = current.pendingSteps - remaining)
        var clues = 0
        var encounters = 0
        while (remaining > 0) {
            if (current.status == ExplorationStatus.READY) {
                current = current.copy(pendingSteps = current.pendingSteps + remaining)
                remaining = 0
                continue
            }
            val before = current.progress
            val used = minOf(remaining, (current.target - current.progress).toLong()).toInt()
            val after = before + used
            remaining -= used
            val crossedClue = current.success && !current.clueSent && before * 100L < current.target * CLUE_PERCENT && after * 100L >= current.target * CLUE_PERCENT
            current = current.copy(
                progress = after,
                clueSent = current.clueSent || crossedClue,
                status = if (after == current.target) ExplorationStatus.READY else if (crossedClue) ExplorationStatus.CLUE else current.status,
                encounterId = if (after == current.target && current.success) current.encounterId ?: UUID.randomUUID().toString() else current.encounterId,
                lootId = if (after == current.target && current.success) current.lootId ?: LootTable.roll(random) else current.lootId,
            )
            if (crossedClue) clues++
            if (after == current.target) {
                if (current.success) {
                    encounters++
                } else {
                    current = begin(random).copy(pendingSteps = current.pendingSteps)
                }
            }
        }
        return ExplorationUpdate(current, clues, encounters)
    }

    fun claim(state: ExplorationState, random: RandomSource): ExplorationUpdate {
        if (state.status != ExplorationStatus.READY || !state.success || state.encounterId == null) {
            return ExplorationUpdate(state)
        }
        val next = begin(random).copy(pendingSteps = state.pendingSteps)
        return addSteps(next, 0, random)
    }
}

object LootTable {
    private val entries = listOf(
        350 to "wood", 120 to "stone", 80 to "soil", 250 to "seed",
        140 to "ore", 50 to "crystal", 9 to "relic", 1 to "mythic_egg",
    )

    fun roll(random: RandomSource): String {
        val roll = random.nextInt(1000)
        var cumulative = 0
        return entries.first { (weight, _) ->
            cumulative += weight
            roll < cumulative
        }.second
    }
}

enum class SearchFeedback { COLD, WARM, HOT, FOUND }
enum class InvestigationStatus { READY, SEARCHING, SOLVED, CLAIMED }

data class InvestigationProgress(
    val encounterId: String,
    val status: InvestigationStatus,
    val target: Int,
    val attempts: Int,
    val found: Boolean,
    val feedback: SearchFeedback?,
)

object InvestigationRules {
    const val LOCATION_COUNT = 5

    fun target(random: RandomSource): Int = random.nextInt(LOCATION_COUNT)

    fun guess(progress: InvestigationProgress, location: Int): InvestigationProgress {
        require(location in 0 until LOCATION_COUNT)
        if (progress.status != InvestigationStatus.SEARCHING || progress.found) return progress
        val distance = abs(progress.target - location)
        val feedback = when {
            distance == 0 -> SearchFeedback.FOUND
            distance == 1 -> SearchFeedback.HOT
            distance == 2 -> SearchFeedback.WARM
            else -> SearchFeedback.COLD
        }
        return progress.copy(
            status = if (feedback == SearchFeedback.FOUND) InvestigationStatus.SOLVED else InvestigationStatus.SEARCHING,
            attempts = progress.attempts + 1,
            found = feedback == SearchFeedback.FOUND,
            feedback = feedback,
        )
    }
}
