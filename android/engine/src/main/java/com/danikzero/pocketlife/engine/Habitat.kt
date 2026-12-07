package com.danikzero.pocketlife.engine

enum class HabitatStructure(val id: String, val costs: Map<String, Int>, val footprintWidth: Int, val footprintHeight: Int) {
    HOUSE("house", mapOf("wood" to 10, "stone" to 5), footprintWidth = 1, footprintHeight = 1),
    GARDEN("garden", mapOf("soil" to 3, "seed" to 2), footprintWidth = 1, footprintHeight = 1),
    WORKSHOP("workshop", mapOf("wood" to 15, "ore" to 8), footprintWidth = 1, footprintHeight = 1),
}

sealed interface CraftResult {
    data object Built : CraftResult
    data object AlreadyBuilt : CraftResult
    data class MissingMaterials(val itemId: String, val required: Int, val available: Int) : CraftResult
}

object HabitatRules {
    fun craft(structure: HabitatStructure, inventory: Map<String, Int>, alreadyBuilt: Boolean): CraftResult {
        if (alreadyBuilt) return CraftResult.AlreadyBuilt
        val missing = structure.costs.entries.firstOrNull { (itemId, amount) -> (inventory[itemId] ?: 0) < amount }
        return if (missing == null) CraftResult.Built
        else CraftResult.MissingMaterials(missing.key, missing.value, inventory[missing.key] ?: 0)
    }

    fun place(
        x: Int,
        y: Int,
        gridWidth: Int,
        gridHeight: Int,
        footprintWidth: Int,
        footprintHeight: Int,
        occupied: Set<GridCell>,
        alreadyPlaced: Boolean,
    ): PlacementResult {
        if (alreadyPlaced) return PlacementResult.AlreadyPlaced
        if (gridWidth <= 0 || gridHeight <= 0 || footprintWidth <= 0 || footprintHeight <= 0 ||
            x < 0 || y < 0 || x + footprintWidth > gridWidth || y + footprintHeight > gridHeight
        ) return PlacementResult.OutOfBounds
        val cells = (x until x + footprintWidth).flatMap { cellX ->
            (y until y + footprintHeight).map { cellY -> GridCell(cellX, cellY) }
        }
        return if (cells.any { it in occupied }) PlacementResult.Occupied else PlacementResult.Placed
    }
}

data class GridCell(val x: Int, val y: Int)

sealed interface PlacementResult {
    data object NotOwned : PlacementResult
    data object Placed : PlacementResult
    data object AlreadyPlaced : PlacementResult
    data object OutOfBounds : PlacementResult
    data object Occupied : PlacementResult
}
