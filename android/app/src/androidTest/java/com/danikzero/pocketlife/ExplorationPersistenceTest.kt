package com.danikzero.pocketlife

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.danikzero.pocketlife.data.ExplorationRepository
import com.danikzero.pocketlife.data.PetRepository
import com.danikzero.pocketlife.data.PocketLifeDatabase
import com.danikzero.pocketlife.engine.GameClock
import com.danikzero.pocketlife.engine.InvestigationStatus
import com.danikzero.pocketlife.engine.SearchFeedback
import com.danikzero.pocketlife.engine.PetActionResult
import com.danikzero.pocketlife.engine.RandomSource
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ExplorationPersistenceTest {
    @Test fun clueInvestigationAndLootClaimArePersistentAndSingleUse() {
        runBlocking {
            val context = ApplicationProvider.getApplicationContext<Context>()
            val databaseName = "exploration-${System.nanoTime()}.db"
            val database = Room.databaseBuilder(context, PocketLifeDatabase::class.java, databaseName).build()
            val clock = object : GameClock { override fun nowMillis() = 10_000L }
            val random = object : RandomSource {
                override fun nextInt(until: Int): Int = when (until) {
                    4501 -> 500 // target 1000
                    else -> 0 // successful attempt, common loot
                }
            }
            val petStore = PetRepository(database, clock)
            val egg = petStore.loadOrCreate()
            val pet = (petStore.hatch("Teste") as PetActionResult.Success).pet
            assertEquals(egg.id, pet.id)
            val exploration = ExplorationRepository(database, clock, random)
            val started = exploration.loadOrCreate(pet.id)
            assertEquals(1000, started.target)

            val clue = exploration.addSteps(pet.id, 800)
            assertEquals(1, clue.newClues)
            val ready = exploration.addSteps(pet.id, 200)
            assertEquals(1, ready.newEncounters)
            assertFalse(exploration.claimReady(pet.id))
            val search = exploration.startInvestigation(pet.id)
            assertEquals(InvestigationStatus.SEARCHING, search?.status)
            val cold = exploration.guessInvestigation(pet.id, 4)
            assertEquals(SearchFeedback.COLD, cold?.feedback)
            assertEquals(1, exploration.investigation(pet.id)?.attempts)
            assertEquals(SearchFeedback.HOT, exploration.guessInvestigation(pet.id, 1)?.feedback)
            assertEquals(InvestigationStatus.SOLVED, exploration.guessInvestigation(pet.id, 0)?.status)
            assertTrue(exploration.claimReady(pet.id))
            assertFalse(exploration.claimReady(pet.id))
            assertEquals(1, exploration.inventory(pet.id).single { it.itemId == "wood" }.quantity)

            val manualAvailability = exploration.manualExpeditionStatus(pet.id)
            assertTrue(manualAvailability.canStart)
            val manualSearch = exploration.startManualExpedition(pet.id)
            assertEquals(InvestigationStatus.SEARCHING, manualSearch?.status)
            assertEquals(manualSearch?.encounterId, exploration.startManualExpedition(pet.id)?.encounterId)
            assertTrue(exploration.manualExpeditionStatus(pet.id).hasActiveEncounter)
            assertEquals(0, exploration.loadOrCreate(pet.id).progress)
            assertEquals(InvestigationStatus.SOLVED, exploration.guessInvestigation(pet.id, manualSearch!!.target)?.status)
            assertTrue(exploration.claimReady(pet.id))
            assertFalse(exploration.claimReady(pet.id))
            assertEquals(2, exploration.inventory(pet.id).single { it.itemId == "wood" }.quantity)
            assertFalse(exploration.manualExpeditionStatus(pet.id).canStart)
            assertEquals(null, exploration.startManualExpedition(pet.id))

            database.close()
            context.deleteDatabase(databaseName)
        }
    }
}
