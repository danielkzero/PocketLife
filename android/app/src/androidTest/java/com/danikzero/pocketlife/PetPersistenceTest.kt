package com.danikzero.pocketlife

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.danikzero.pocketlife.data.PetRepository
import com.danikzero.pocketlife.data.PocketLifeDatabase
import com.danikzero.pocketlife.engine.GameClock
import com.danikzero.pocketlife.engine.PetActionResult
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PetPersistenceTest {
    @Test fun petAndActionStateSurviveDatabaseCloseAndReopen() {
        runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val databaseName = "persistence-${System.nanoTime()}.db"
        val clock = object : GameClock { override fun nowMillis() = 1_000L }

        var database = Room.databaseBuilder(context, PocketLifeDatabase::class.java, databaseName).build()
        var repository = PetRepository(database, clock)
        val egg = repository.loadOrCreate()
        val baby = (repository.hatch("Mimo") as PetActionResult.Success).pet
        assertEquals(egg.id, baby.id)
        (repository.feed() as PetActionResult.Success)
        database.close()

        database = Room.databaseBuilder(context, PocketLifeDatabase::class.java, databaseName).build()
        repository = PetRepository(database, clock)
        val restored = repository.loadOrCreate()
        assertEquals("Mimo", restored.name)
        assertEquals(baby.id, restored.id)
        assertFalse(restored.hasFood)
        assertEquals(100, restored.needs.satiety)
        database.close()
        context.deleteDatabase(databaseName)
        }
    }
}
