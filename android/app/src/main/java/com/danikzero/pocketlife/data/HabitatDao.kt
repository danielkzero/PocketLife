package com.danikzero.pocketlife.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface HabitatDao {
    @Query("SELECT * FROM habitat_structures WHERE petId = :petId ORDER BY builtAt")
    suspend fun getStructures(petId: String): List<HabitatStructureEntity>

    @Query("SELECT * FROM habitat_structures WHERE petId = :petId ORDER BY builtAt")
    fun observeStructures(petId: String): Flow<List<HabitatStructureEntity>>

    @Query("SELECT * FROM inventory WHERE petId = :petId AND quantity > 0 ORDER BY itemId")
    suspend fun getInventory(petId: String): List<InventoryEntity>

    @Query("SELECT * FROM inventory WHERE petId = :petId AND quantity > 0 ORDER BY itemId")
    fun observeInventory(petId: String): Flow<List<InventoryEntity>>

    @Query("SELECT COUNT(*) FROM encounters WHERE petId = :petId AND status = 'CLAIMED'")
    fun observeClaimedEncounters(petId: String): Flow<Int>

    @Query("SELECT EXISTS(SELECT 1 FROM habitat_structures WHERE petId = :petId AND structureId = :structureId)")
    suspend fun hasStructure(petId: String, structureId: String): Boolean

    @Query("SELECT quantity FROM inventory WHERE petId = :petId AND itemId = :itemId")
    suspend fun quantity(petId: String, itemId: String): Int?

    @Query("UPDATE inventory SET quantity = quantity - :amount WHERE petId = :petId AND itemId = :itemId AND quantity >= :amount")
    suspend fun consume(petId: String, itemId: String, amount: Int): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertStructure(structure: HabitatStructureEntity): Long

    @Query("UPDATE habitat_structures SET gridX = :x, gridY = :y WHERE id = :id AND gridX IS NULL AND gridY IS NULL")
    suspend fun placeStructure(id: String, x: Int, y: Int): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertEvent(event: GameEventEntity): Long
}
