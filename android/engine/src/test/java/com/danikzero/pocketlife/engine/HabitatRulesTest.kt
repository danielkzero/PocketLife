package com.danikzero.pocketlife.engine

import org.junit.Assert.assertEquals
import org.junit.Test

class HabitatRulesTest {
    @Test fun workshopRequiresBothResourcesAndCanOnlyBeBuiltOnce() {
        assertEquals(
            CraftResult.MissingMaterials("wood", 15, 14),
            HabitatRules.craft(HabitatStructure.WORKSHOP, mapOf("wood" to 14, "ore" to 8), false),
        )
        assertEquals(
            CraftResult.MissingMaterials("ore", 8, 7),
            HabitatRules.craft(HabitatStructure.WORKSHOP, mapOf("wood" to 15, "ore" to 7), false),
        )
        assertEquals(
            CraftResult.Built,
            HabitatRules.craft(HabitatStructure.WORKSHOP, mapOf("wood" to 15, "ore" to 8), false),
        )
        assertEquals(
            CraftResult.AlreadyBuilt,
            HabitatRules.craft(HabitatStructure.WORKSHOP, mapOf("wood" to 30, "ore" to 16), true),
        )
    }

    @Test fun placementChecksBoundsFootprintAndCollision() {
        val occupied = setOf(GridCell(2, 2))
        assertEquals(
            PlacementResult.Placed,
            HabitatRules.place(0, 0, 5, 5, 2, 2, occupied, alreadyPlaced = false),
        )
        assertEquals(
            PlacementResult.Occupied,
            HabitatRules.place(1, 1, 5, 5, 2, 2, occupied, alreadyPlaced = false),
        )
        assertEquals(
            PlacementResult.OutOfBounds,
            HabitatRules.place(4, 4, 5, 5, 2, 2, emptySet(), alreadyPlaced = false),
        )
        assertEquals(
            PlacementResult.AlreadyPlaced,
            HabitatRules.place(0, 0, 5, 5, 1, 1, emptySet(), alreadyPlaced = true),
        )
    }
}
