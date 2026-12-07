package com.danikzero.pocketlife.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction

@Dao
abstract class ExplorationDao {
    @Query("SELECT * FROM exploration WHERE petId = :petId")
    abstract suspend fun getState(petId: String): ExplorationEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun putState(state: ExplorationEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    abstract suspend fun insertEncounter(encounter: EncounterEntity)

    @Query("SELECT * FROM encounters WHERE id = :id")
    abstract suspend fun getEncounter(id: String): EncounterEntity?

    @Query("SELECT * FROM manual_expeditions WHERE petId = :petId")
    abstract suspend fun getManualExpedition(petId: String): ManualExpeditionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun putManualExpedition(expedition: ManualExpeditionEntity)

    @Query("SELECT * FROM inventory WHERE petId = :petId AND quantity > 0 ORDER BY itemId")
    abstract suspend fun getInventory(petId: String): List<InventoryEntity>

    @Query("UPDATE encounters SET status = 'CLAIMED', claimedAt = :now WHERE id = :id AND status = 'SOLVED'")
    abstract suspend fun claimEncounter(id: String, now: Long): Int

    @Query("UPDATE encounters SET status = 'SEARCHING' WHERE id = :id AND status = 'READY'")
    abstract suspend fun startInvestigation(id: String): Int

    @Query("UPDATE encounters SET status = :status, investigationAttempts = :attempts, investigationFound = :found, lastFeedback = :feedback WHERE id = :id AND status = 'SEARCHING' AND investigationFound = 0")
    abstract suspend fun updateInvestigation(id: String, status: String, attempts: Int, found: Boolean, feedback: String): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    abstract suspend fun insertEvent(event: GameEventEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    abstract suspend fun insertInventory(item: InventoryEntity)

    @Query("UPDATE inventory SET quantity = quantity + :amount WHERE petId = :petId AND itemId = :itemId")
    abstract suspend fun incrementInventory(petId: String, itemId: String, amount: Int): Int

    @Transaction
    open suspend fun addLoot(petId: String, itemId: String) {
        if (incrementInventory(petId, itemId, 1) == 0) insertInventory(InventoryEntity(petId, itemId, 1))
    }
}
