package com.danikzero.pocketlife.data

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(entities = [PetEntity::class, NeedsEntity::class, InventoryEntity::class, ExplorationEntity::class, EncounterEntity::class, GameEventEntity::class, ManualExpeditionEntity::class, HabitatStructureEntity::class], version = 7, exportSchema = true)
abstract class PocketLifeDatabase : RoomDatabase() {
    abstract fun petDao(): PetDao
    abstract fun explorationDao(): ExplorationDao
    abstract fun habitatDao(): HabitatDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS exploration (petId TEXT NOT NULL PRIMARY KEY, progress INTEGER NOT NULL, target INTEGER NOT NULL, success INTEGER NOT NULL, clueSent INTEGER NOT NULL, status TEXT NOT NULL, encounterId TEXT, lootId TEXT, pendingSteps INTEGER NOT NULL, FOREIGN KEY(petId) REFERENCES pets(id) ON UPDATE NO ACTION ON DELETE CASCADE)")
                db.execSQL("CREATE TABLE IF NOT EXISTS encounters (id TEXT NOT NULL PRIMARY KEY, petId TEXT NOT NULL, status TEXT NOT NULL, lootId TEXT NOT NULL, createdAt INTEGER NOT NULL, claimedAt INTEGER, FOREIGN KEY(petId) REFERENCES pets(id) ON UPDATE NO ACTION ON DELETE CASCADE)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_encounters_petId_status ON encounters(petId, status)")
                db.execSQL("CREATE TABLE IF NOT EXISTS events (id TEXT NOT NULL PRIMARY KEY, petId TEXT NOT NULL, type TEXT NOT NULL, payloadVersion INTEGER NOT NULL, payload TEXT NOT NULL, createdAt INTEGER NOT NULL, FOREIGN KEY(petId) REFERENCES pets(id) ON UPDATE NO ACTION ON DELETE CASCADE)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_events_petId_createdAt ON events(petId, createdAt)")
            }
        }
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE exploration ADD COLUMN stepBaseline INTEGER")
                db.execSQL("ALTER TABLE exploration ADD COLUMN bootMarker INTEGER")
            }
        }
        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE encounters ADD COLUMN investigationTarget INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE encounters ADD COLUMN investigationAttempts INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE encounters ADD COLUMN investigationFound INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE encounters ADD COLUMN lastFeedback TEXT")
            }
        }
        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS manual_expeditions (petId TEXT NOT NULL PRIMARY KEY, lastStartedAt INTEGER NOT NULL, encounterId TEXT, FOREIGN KEY(petId) REFERENCES pets(id) ON UPDATE NO ACTION ON DELETE CASCADE)")
            }
        }
        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS habitat_structures (id TEXT NOT NULL PRIMARY KEY, petId TEXT NOT NULL, structureId TEXT NOT NULL, builtAt INTEGER NOT NULL, FOREIGN KEY(petId) REFERENCES pets(id) ON UPDATE NO ACTION ON DELETE CASCADE)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_habitat_structures_petId_structureId ON habitat_structures(petId, structureId)")
            }
        }
        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE habitat_structures ADD COLUMN gridX INTEGER")
                db.execSQL("ALTER TABLE habitat_structures ADD COLUMN gridY INTEGER")
            }
        }
    }
}
