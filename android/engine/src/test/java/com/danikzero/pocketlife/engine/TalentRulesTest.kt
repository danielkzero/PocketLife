package com.danikzero.pocketlife.engine

import org.junit.Assert.assertEquals
import org.junit.Test

class TalentRulesTest {
    @Test fun talentsFollowPersistentExperiences() {
        assertEquals(emptySet<Talent>(), TalentRules.unlocked(0, emptySet()))
        assertEquals(setOf(Talent.EXPLORER), TalentRules.unlocked(1, emptySet()))
        assertEquals(setOf(Talent.ARTISAN), TalentRules.unlocked(0, setOf(HabitatStructure.HOUSE.id)))
        assertEquals(
            setOf(Talent.EXPLORER, Talent.ARTISAN, Talent.FARMER),
            TalentRules.unlocked(2, setOf(HabitatStructure.GARDEN.id, HabitatStructure.WORKSHOP.id)),
        )
    }
}
