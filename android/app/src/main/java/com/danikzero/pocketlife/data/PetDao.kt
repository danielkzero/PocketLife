package com.danikzero.pocketlife.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
abstract class PetDao {
    @Transaction
    @Query("SELECT * FROM pets LIMIT 1")
    abstract fun observePet(): Flow<PetWithNeeds?>

    @Transaction
    @Query("SELECT * FROM pets LIMIT 1")
    abstract suspend fun getPet(): PetWithNeeds?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    abstract suspend fun insertPet(pet: PetEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun putNeeds(needs: NeedsEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun putInventory(item: InventoryEntity)

    @Update
    abstract suspend fun updatePet(pet: PetEntity)

    @Query("SELECT * FROM needs WHERE petId = :petId")
    abstract suspend fun getNeeds(petId: String): NeedsEntity?

    @Query("SELECT * FROM inventory WHERE petId = :petId AND itemId = 'starter_food'")
    abstract suspend fun getFood(petId: String): InventoryEntity?

    @Transaction
    open suspend fun save(pet: PetEntity, needs: NeedsEntity, food: InventoryEntity) {
        updatePet(pet)
        putNeeds(needs)
        putInventory(food)
    }

    @Transaction
    open suspend fun updateNeedsAndFood(pet: PetEntity, needs: NeedsEntity, food: InventoryEntity) {
        updatePet(pet)
        putNeeds(needs)
        putInventory(food)
    }
}
