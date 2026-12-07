package com.danikzero.pocketlife.data

import androidx.room.withTransaction
import com.danikzero.pocketlife.engine.CraftResult
import com.danikzero.pocketlife.engine.GameClock
import com.danikzero.pocketlife.engine.HabitatRules
import com.danikzero.pocketlife.engine.HabitatStructure
import com.danikzero.pocketlife.engine.GridCell
import com.danikzero.pocketlife.engine.PlacementResult
import com.danikzero.pocketlife.engine.Talent
import com.danikzero.pocketlife.engine.TalentRules
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

class HabitatRepository(private val database: PocketLifeDatabase, private val clock: GameClock) {
    private val dao = database.habitatDao()

    suspend fun structures(petId: String): List<HabitatStructureEntity> = dao.getStructures(petId)

    suspend fun inventory(petId: String): List<InventoryEntity> = dao.getInventory(petId)

    fun observeStructures(petId: String): Flow<List<HabitatStructureEntity>> = dao.observeStructures(petId)

    fun observeInventory(petId: String): Flow<List<InventoryEntity>> = dao.observeInventory(petId)

    fun observeTalents(petId: String): Flow<Set<Talent>> = combine(
        dao.observeStructures(petId), dao.observeClaimedEncounters(petId),
    ) { structures, claimed ->
        TalentRules.unlocked(claimed, structures.map { it.structureId }.toSet())
    }

    suspend fun craft(petId: String, structure: HabitatStructure): CraftResult = database.withTransaction {
        val inventory = structure.costs.keys.associateWith { dao.quantity(petId, it) ?: 0 }
        val result = HabitatRules.craft(structure, inventory, dao.hasStructure(petId, structure.id))
        if (result != CraftResult.Built) return@withTransaction result

        for ((itemId, amount) in structure.costs) {
            if (dao.consume(petId, itemId, amount) != 1) {
                error("Inventory changed during habitat transaction")
            }
        }
        val now = clock.nowMillis()
        check(dao.insertStructure(HabitatStructureEntity(UUID.randomUUID().toString(), petId, structure.id, now, null, null)) != -1L)
        dao.insertEvent(GameEventEntity(UUID.randomUUID().toString(), petId, "habitat_structure_built", 1, "{\"structureId\":\"${structure.id}\"}", now))
        CraftResult.Built
    }

    suspend fun place(
        petId: String,
        structure: HabitatStructure,
        x: Int,
        y: Int,
        gridWidth: Int,
        gridHeight: Int,
    ): PlacementResult = database.withTransaction {
        val owned = dao.getStructures(petId).firstOrNull { it.structureId == structure.id }
            ?: return@withTransaction PlacementResult.NotOwned
        val cells = dao.getStructures(petId).flatMap { placed ->
            val placedX = placed.gridX
            val placedY = placed.gridY
            if (placedX == null || placedY == null) emptyList()
            else {
                val size = HabitatStructure.entries.firstOrNull { it.id == placed.structureId }
                if (size == null) emptyList() else (placedX until placedX + size.footprintWidth).flatMap { cellX ->
                    (placedY until placedY + size.footprintHeight).map { cellY -> GridCell(cellX, cellY) }
                }
            }
        }.toSet()
        val result = HabitatRules.place(
            x, y, gridWidth, gridHeight, structure.footprintWidth, structure.footprintHeight,
            cells, alreadyPlaced = owned.gridX != null && owned.gridY != null,
        )
        if (result != PlacementResult.Placed) return@withTransaction result
        if (dao.placeStructure(owned.id, x, y) != 1) return@withTransaction PlacementResult.AlreadyPlaced
        dao.insertEvent(GameEventEntity(UUID.randomUUID().toString(), petId, "habitat_structure_placed", 1, "{\"structureId\":\"${structure.id}\",\"x\":$x,\"y\":$y}", clock.nowMillis()))
        PlacementResult.Placed
    }
}
