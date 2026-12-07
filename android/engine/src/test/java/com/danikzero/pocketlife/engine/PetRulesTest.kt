package com.danikzero.pocketlife.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PetRulesTest {
    private val egg = Pet(bornAt = 0)

    @Test fun hatchRequiresNameAndCanHappenOnce() {
        assertEquals(PetActionResult.Rejected(Rejection.NAME_REQUIRED), PetRules.hatch(egg, " ", 10))
        val baby = (PetRules.hatch(egg, "  Lua  ", 10) as PetActionResult.Success).pet
        assertEquals("Lua", baby.name)
        assertEquals(LifeStage.BABY, baby.stage)
        assertEquals(PetActionResult.Rejected(Rejection.ALREADY_NAMED), PetRules.hatch(baby, "Sol", 20))
    }

    @Test fun petCanBeRenamedAfterHatching() {
        val baby = egg.copy(stage = LifeStage.BABY, name = "Lulu", version = 2)
        val renamed = (PetRules.rename(baby, "  Mimi  ") as PetActionResult.Success).pet
        assertEquals("Mimi", renamed.name)
        assertEquals(3L, renamed.version)
        assertEquals(PetActionResult.Rejected(Rejection.NAME_REQUIRED), PetRules.rename(baby, " "))
        assertEquals(PetActionResult.Rejected(Rejection.STILL_EGG), PetRules.rename(egg, "Mimi"))
    }

    @Test fun feedConsumesFoodOnlyOnceAndClampsSatiety() {
        val baby = egg.copy(stage = LifeStage.BABY, needs = Needs(satiety = 90))
        val fed = (PetRules.feed(baby) as PetActionResult.Success).pet
        assertEquals(100, fed.needs.satiety)
        assertFalse(fed.hasFood)
        assertEquals(PetActionResult.Rejected(Rejection.NO_FOOD), PetRules.feed(fed))
    }

    @Test fun playUsesEnergyAndIncreasesHappinessWithinBounds() {
        val baby = egg.copy(stage = LifeStage.BABY, needs = Needs(energy = 15, happiness = 95))
        val played = (PetRules.play(baby) as PetActionResult.Success).pet
        assertEquals(5, played.needs.energy)
        assertEquals(100, played.needs.happiness)
        assertEquals(PetActionResult.Rejected(Rejection.TOO_TIRED), PetRules.play(played))
    }

    @Test fun sleepingBlocksCareUntilEnergyRecovers() {
        val asleep = egg.copy(stage = LifeStage.BABY, needs = Needs(energy = 0), hasFood = true)
        assertEquals(PetActionResult.Rejected(Rejection.SLEEPING), PetRules.feed(asleep))
        assertEquals(PetActionResult.Rejected(Rejection.SLEEPING), PetRules.play(asleep))
        val awake = PetRules.advance(asleep, 60 * 60 * 1000L)
        assertEquals(10, awake.needs.energy)
        assertTrue(PetRules.feed(awake) is PetActionResult.Success)
        assertTrue(PetRules.play(awake) is PetActionResult.Success)
    }

    @Test fun timeAdvancesNeedsByAwakeHoursAndClampsAfterLongAbsence() {
        val baby = egg.copy(stage = LifeStage.BABY, needs = Needs(80, 80, 70, 80, 100))
        val afterTwoHours = PetRules.advance(baby, 2 * 60 * 60 * 1000L)
        assertEquals(74, afterTwoHours.needs.satiety)
        assertEquals(76, afterTwoHours.needs.energy)
        assertEquals(68, afterTwoHours.needs.happiness)
        val longAbsence = PetRules.advance(baby, 30 * 60 * 60 * 1000L)
        assertEquals(8, longAbsence.needs.satiety)
        assertEquals(32, longAbsence.needs.energy)
        assertTrue(longAbsence.needs.health >= 0)
    }

    @Test fun negativeTimeDoesNotReverseOrAdvanceNeeds() {
        val baby = egg.copy(stage = LifeStage.BABY, lastUpdated = 1000)
        val result = PetRules.advance(baby, 0)
        assertEquals(baby.needs, result.needs)
        assertEquals(1000L, result.lastUpdated)
    }

    @Test fun partialHourDoesNotDiscardElapsedTime() {
        val baby = egg.copy(stage = LifeStage.BABY, lastUpdated = 0)
        val atThirtyMinutes = PetRules.advance(baby, 30 * 60 * 1000L)
        assertEquals(baby, atThirtyMinutes)
        val atOneHour = PetRules.advance(atThirtyMinutes, 60 * 60 * 1000L)
        assertEquals(77, atOneHour.needs.satiety)
        assertEquals(78, atOneHour.needs.energy)
    }

    @Test fun exhaustedEnergyRecoversDuringRemainingSleepHours() {
        val tired = egg.copy(stage = LifeStage.BABY, lastUpdated = 0, needs = Needs(80, 30, 70, 80, 100))
        val afterTwentyFourHours = PetRules.advance(tired, 24 * 60 * 60 * 1000L)
        assertEquals(35, afterTwentyFourHours.needs.satiety)
        assertEquals(90, afterTwentyFourHours.needs.energy)
        assertEquals(55, afterTwentyFourHours.needs.happiness)
    }

    @Test fun cappedAbsenceIsNotAppliedAgainOnNextRefresh() {
        val baby = egg.copy(stage = LifeStage.BABY, needs = Needs(80, 80, 70, 80, 100))
        val first = PetRules.advance(baby, 30 * 60 * 60 * 1000L)
        val second = PetRules.advance(first, 30 * 60 * 60 * 1000L)
        assertEquals(first, second)
    }
}
