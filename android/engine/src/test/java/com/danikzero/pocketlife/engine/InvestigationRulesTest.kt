package com.danikzero.pocketlife.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class InvestigationRulesTest {
    @Test fun feedbackGetsWarmerAsSearchApproachesTargetAndOnlyExactChoiceSolves() {
        var progress = InvestigationProgress("encounter", InvestigationStatus.SEARCHING, target = 2, attempts = 0, found = false, feedback = null)
        progress = InvestigationRules.guess(progress, 0)
        assertEquals(SearchFeedback.WARM, progress.feedback)
        assertEquals(1, progress.attempts)
        progress = InvestigationRules.guess(progress, 1)
        assertEquals(SearchFeedback.HOT, progress.feedback)
        assertEquals(2, progress.attempts)
        progress = InvestigationRules.guess(progress, 2)
        assertEquals(SearchFeedback.FOUND, progress.feedback)
        assertEquals(InvestigationStatus.SOLVED, progress.status)
        assertTrue(progress.found)
        assertEquals(3, progress.attempts)
        assertEquals(progress, InvestigationRules.guess(progress, 4))
    }

    @Test fun farChoiceIsColdAndTargetUsesOneOfFiveLocations() {
        val random = object : RandomSource {
            override fun nextInt(until: Int): Int = (until - 1).also { assertEquals(InvestigationRules.LOCATION_COUNT, until) }
        }
        assertEquals(4, InvestigationRules.target(random))
        val state = InvestigationProgress("encounter", InvestigationStatus.SEARCHING, target = 4, attempts = 0, found = false, feedback = null)
        assertEquals(SearchFeedback.COLD, InvestigationRules.guess(state, 0).feedback)
    }
}
