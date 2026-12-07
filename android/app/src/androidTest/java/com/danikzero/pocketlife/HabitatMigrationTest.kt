package com.danikzero.pocketlife

import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.danikzero.pocketlife.data.PocketLifeDatabase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class HabitatMigrationTest {
    @get:Rule val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        PocketLifeDatabase::class.java,
        emptyList(),
        FrameworkSQLiteOpenHelperFactory(),
    )

    @Test fun migrationFromFivePreservesPetInventoryAndExploration() {
        val name = "habitat-from-five-${System.nanoTime()}.db"
        helper.createDatabase(name, 5).apply {
            execSQL("INSERT INTO pets (id, speciesId, name, stage, bornAt, lastUpdated, version) VALUES ('pet-1', 'pocketling', 'Mimo', 'BABY', 1000, 1000, 1)")
            execSQL("INSERT INTO inventory (petId, itemId, quantity) VALUES ('pet-1', 'wood', 12)")
            execSQL("INSERT INTO exploration (petId, progress, target, success, clueSent, status, pendingSteps, stepBaseline, bootMarker) VALUES ('pet-1', 70, 1000, 1, 0, 'WAITING', 0, 123, 2)")
            close()
        }
        helper.runMigrationsAndValidate(
            name, 7, true,
            PocketLifeDatabase.MIGRATION_5_6,
            PocketLifeDatabase.MIGRATION_6_7,
        ).apply {
            query("SELECT name FROM pets WHERE id = 'pet-1'").use { cursor ->
                cursor.moveToFirst()
                assertEquals("Mimo", cursor.getString(0))
            }
            query("SELECT quantity FROM inventory WHERE petId = 'pet-1' AND itemId = 'wood'").use { cursor ->
                cursor.moveToFirst()
                assertEquals(12, cursor.getInt(0))
            }
            query("SELECT progress, stepBaseline FROM exploration WHERE petId = 'pet-1'").use { cursor ->
                cursor.moveToFirst()
                assertEquals(70, cursor.getInt(0))
                assertEquals(123L, cursor.getLong(1))
            }
            close()
        }
    }

    @Test fun migrationFromSixKeepsBuiltWorkshopReadyForPlacement() {
        val name = "habitat-from-six-${System.nanoTime()}.db"
        helper.createDatabase(name, 6).apply {
            execSQL("INSERT INTO pets (id, speciesId, name, stage, bornAt, lastUpdated, version) VALUES ('pet-1', 'pocketling', 'Mimo', 'BABY', 1000, 1000, 1)")
            execSQL("INSERT INTO habitat_structures (id, petId, structureId, builtAt) VALUES ('workshop-1', 'pet-1', 'workshop', 2000)")
            close()
        }
        helper.runMigrationsAndValidate(name, 7, true, PocketLifeDatabase.MIGRATION_6_7).apply {
            query("SELECT structureId, gridX, gridY FROM habitat_structures WHERE id = 'workshop-1'").use { cursor ->
                cursor.moveToFirst()
                assertEquals("workshop", cursor.getString(0))
                assertNull(cursor.getString(1))
                assertNull(cursor.getString(2))
            }
            close()
        }
    }
}
