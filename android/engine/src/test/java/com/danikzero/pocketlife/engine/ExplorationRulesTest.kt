package com.danikzero.pocketlife.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExplorationRulesTest {
    @Test fun successfulTargetCreatesOneClueAtEightyPercentAndReadyAtTarget() {
        val start = ExplorationState(progress = 0, target = 1000, success = true)
        val clue = ExplorationRules.addSteps(start, 800, SequenceRandomSource())
        assertEquals(1, clue.newClues)
        assertEquals(ExplorationStatus.CLUE, clue.state.status)
        val ready = ExplorationRules.addSteps(clue.state, 200, SequenceRandomSource())
        assertEquals(0, ready.newClues)
        assertEquals(1, ready.newEncounters)
        assertEquals(ExplorationStatus.READY, ready.state.status)
        assertNotNull(ready.state.encounterId)
    }

    @Test fun failedAttemptDoesNotSendClueAndStartsAnotherAttemptAtTarget() {
        val failed = ExplorationState(progress = 0, target = 1000, success = false)
        val result = ExplorationRules.addSteps(failed, 1000, SequenceRandomSource(500, 0))
        assertEquals(0, result.newClues)
        assertEquals(0, result.newEncounters)
        assertEquals(0, result.state.progress)
        assertEquals(1000, result.state.target)
        assertTrue(result.state.success)
    }

    @Test fun largeBatchPreservesOverflowBehindReadyEncounterAndClaimIsSingleStateTransition() {
        val start = ExplorationState(0, 1000, true)
        val result = ExplorationRules.addSteps(start, 1800, SequenceRandomSource())
        assertEquals(800L, result.state.pendingSteps)
        val claimed = ExplorationRules.claim(result.state, SequenceRandomSource(500, 0))
        assertEquals(800, claimed.state.progress)
        assertEquals(0L, claimed.state.pendingSteps)
        assertEquals(ExplorationStatus.CLUE, claimed.state.status)
    }

    @Test fun targetIsUniformRangeAndNegativeDeltasAreIgnored() {
        val state = ExplorationRules.begin(SequenceRandomSource(0, 99))
        assertEquals(500, state.target)
        assertFalse(state.success)
        val unchanged = ExplorationRules.addSteps(state, -10, SequenceRandomSource())
        assertEquals(state, unchanged.state)
    }

    private class SequenceRandomSource(private vararg val values: Int) : RandomSource {
        private var index = 0
        override fun nextInt(until: Int): Int {
            val value = if (index < values.size) values[index++] else 0
            require(value in 0 until until)
            return value
        }
    }
}
