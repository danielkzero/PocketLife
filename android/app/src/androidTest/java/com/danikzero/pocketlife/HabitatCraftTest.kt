package com.danikzero.pocketlife

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.danikzero.pocketlife.data.HabitatRepository
import com.danikzero.pocketlife.data.InventoryEntity
import com.danikzero.pocketlife.data.PetRepository
import com.danikzero.pocketlife.data.PocketLifeDatabase
import com.danikzero.pocketlife.engine.CraftResult
import com.danikzero.pocketlife.engine.GameClock
import com.danikzero.pocketlife.engine.HabitatStructure
import com.danikzero.pocketlife.engine.PetActionResult
import com.danikzero.pocketlife.engine.PlacementResult
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class HabitatCraftTest {
    @Test fun craftingDebitsResourcesOnceAndPersistsStructure() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val database = Room.inMemoryDatabaseBuilder(context, PocketLifeDatabase::class.java).build()
        val clock = object : GameClock { override fun nowMillis() = 20_000L }
        val petRepository = PetRepository(database, clock)
        val pet = petRepository.loadOrCreate()
        assertTrue(petRepository.hatch("Oficina") is PetActionResult.Success)
        database.petDao().putInventory(InventoryEntity(pet.id, "wood", 30))
        database.petDao().putInventory(InventoryEntity(pet.id, "ore", 10))
        database.petDao().putInventory(InventoryEntity(pet.id, "stone", 5))
        database.petDao().putInventory(InventoryEntity(pet.id, "soil", 3))
        database.petDao().putInventory(InventoryEntity(pet.id, "seed", 2))

        val habitat = HabitatRepository(database, clock)
        assertEquals(CraftResult.Built, habitat.craft(pet.id, HabitatStructure.WORKSHOP))
        assertEquals(CraftResult.AlreadyBuilt, habitat.craft(pet.id, HabitatStructure.WORKSHOP))
        assertEquals(1, habitat.structures(pet.id).size)
        assertEquals(PlacementResult.Placed, habitat.place(pet.id, HabitatStructure.WORKSHOP, 4, 4, 5, 5))
        assertEquals(PlacementResult.AlreadyPlaced, habitat.place(pet.id, HabitatStructure.WORKSHOP, 1, 1, 5, 5))
        assertEquals(4, habitat.structures(pet.id).single().gridX)
        assertEquals(4, habitat.structures(pet.id).single().gridY)
        assertEquals(CraftResult.Built, habitat.craft(pet.id, HabitatStructure.HOUSE))
        assertEquals(CraftResult.AlreadyBuilt, habitat.craft(pet.id, HabitatStructure.HOUSE))
        assertEquals(PlacementResult.Occupied, habitat.place(pet.id, HabitatStructure.HOUSE, 4, 4, 5, 5))
        assertEquals(PlacementResult.Placed, habitat.place(pet.id, HabitatStructure.HOUSE, 0, 0, 5, 5))
        assertEquals(CraftResult.Built, habitat.craft(pet.id, HabitatStructure.GARDEN))
        assertEquals(CraftResult.AlreadyBuilt, habitat.craft(pet.id, HabitatStructure.GARDEN))
        assertEquals(PlacementResult.Placed, habitat.place(pet.id, HabitatStructure.GARDEN, 1, 0, 5, 5))
        assertEquals(3, habitat.structures(pet.id).size)
        assertEquals(5, habitat.inventory(pet.id).single { it.itemId == "wood" }.quantity)
        assertEquals(2, habitat.inventory(pet.id).single { it.itemId == "ore" }.quantity)
        assertEquals(0, habitat.inventory(pet.id).count { it.itemId in listOf("stone", "soil", "seed") })
        database.close()
    }
}
