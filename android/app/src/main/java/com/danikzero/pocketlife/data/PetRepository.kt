package com.danikzero.pocketlife.data

import androidx.room.withTransaction
import com.danikzero.pocketlife.engine.GameClock
import com.danikzero.pocketlife.engine.Pet
import com.danikzero.pocketlife.engine.PetActionResult
import com.danikzero.pocketlife.engine.PetRules
import com.danikzero.pocketlife.engine.PetStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

class PetRepository(private val database: PocketLifeDatabase, private val clock: GameClock) : PetStore {
    private val dao = database.petDao()

    override fun observePet(): Flow<Pet?> = dao.observePet().map { it?.toDomain() }

    override suspend fun loadOrCreate(): Pet = database.withTransaction {
        val existing = dao.getPet()?.toDomain()
        if (existing != null) {
            val advanced = PetRules.advance(existing, clock.nowMillis())
            if (advanced != existing) save(advanced)
            advanced
        } else {
            val now = clock.nowMillis()
            val egg = Pet(id = UUID.randomUUID().toString(), bornAt = now, lastUpdated = now)
            val (petRow, needsRow, foodRow) = egg.toEntities()
            dao.insertPet(petRow)
            dao.putNeeds(needsRow)
            dao.putInventory(foodRow)
            egg
        }
    }

    override suspend fun hatch(name: String): PetActionResult = mutate { pet -> PetRules.hatch(pet, name, clock.nowMillis()) }
    override suspend fun rename(name: String): PetActionResult = mutate { pet -> PetRules.rename(pet, name) }
    override suspend fun feed(): PetActionResult = mutate(PetRules::feed)
    override suspend fun play(): PetActionResult = mutate(PetRules::play)

    override suspend fun refresh(): Pet = database.withTransaction {
        val pet = dao.getPet()?.toDomain() ?: return@withTransaction loadOrCreate()
        val advanced = PetRules.advance(pet, clock.nowMillis())
        if (advanced != pet) save(advanced)
        advanced
    }

    private suspend fun mutate(action: (Pet) -> PetActionResult): PetActionResult = database.withTransaction {
        val pet = dao.getPet()?.toDomain() ?: return@withTransaction PetActionResult.Rejected(com.danikzero.pocketlife.engine.Rejection.STILL_EGG)
        val advanced = PetRules.advance(pet, clock.nowMillis())
        when (val result = action(advanced)) {
            is PetActionResult.Success -> {
                save(result.pet)
                result
            }
            is PetActionResult.Rejected -> {
                if (advanced != pet) save(advanced)
                result
            }
        }
    }

    private suspend fun save(pet: Pet) {
        val (petRow, needsRow, foodRow) = pet.toEntities()
        dao.save(petRow, needsRow, foodRow)
    }
}
