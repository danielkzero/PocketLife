package com.danikzero.pocketlife.engine

enum class Talent { EXPLORER, ARTISAN, FARMER }

object TalentRules {
    fun unlocked(claimedEncounters: Int, builtStructures: Set<String>): Set<Talent> = buildSet {
        if (claimedEncounters > 0) add(Talent.EXPLORER)
        if (builtStructures.isNotEmpty()) add(Talent.ARTISAN)
        if (HabitatStructure.GARDEN.id in builtStructures) add(Talent.FARMER)
    }
}
