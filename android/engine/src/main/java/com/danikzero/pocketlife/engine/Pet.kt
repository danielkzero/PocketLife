package com.danikzero.pocketlife.engine

import java.util.UUID

enum class LifeStage { EGG, BABY }

data class Needs(
    val satiety: Int = 80,
    val energy: Int = 80,
    val happiness: Int = 70,
    val hygiene: Int = 80,
    val health: Int = 100,
) {
    fun clamped() = copy(
        satiety = satiety.coerceIn(0, 100),
        energy = energy.coerceIn(0, 100),
        happiness = happiness.coerceIn(0, 100),
        hygiene = hygiene.coerceIn(0, 100),
        health = health.coerceIn(0, 100),
    )
}

data class Pet(
    val id: String = UUID.randomUUID().toString(),
    val speciesId: String = "pocketling",
    val name: String = "",
    val stage: LifeStage = LifeStage.EGG,
    val bornAt: Long,
    val lastUpdated: Long = bornAt,
    val version: Long = 0,
    val needs: Needs = Needs(),
    val hasFood: Boolean = true,
)

sealed interface PetActionResult {
    data class Success(val pet: Pet) : PetActionResult
    data class Rejected(val reason: Rejection) : PetActionResult
}

enum class Rejection { STILL_EGG, ALREADY_NAMED, NAME_REQUIRED, NO_FOOD, TOO_TIRED, SLEEPING }

object PetRules {
    private const val MAX_OFFLINE_MILLIS = 24L * 60L * 60L * 1000L
    private const val HOUR_MILLIS = 60L * 60L * 1000L

    fun hatch(pet: Pet, name: String, nowMillis: Long): PetActionResult {
        if (pet.stage != LifeStage.EGG) return PetActionResult.Rejected(Rejection.ALREADY_NAMED)
        if (name.isBlank()) return PetActionResult.Rejected(Rejection.NAME_REQUIRED)
        return PetActionResult.Success(pet.copy(
            name = name.trim().take(24),
            stage = LifeStage.BABY,
            bornAt = nowMillis,
            lastUpdated = nowMillis,
            version = pet.version + 1,
        ))
    }

    fun advance(pet: Pet, nowMillis: Long): Pet {
        if (nowMillis <= pet.lastUpdated) return pet
        val elapsedBeforeCap = nowMillis - pet.lastUpdated
        val elapsed = elapsedBeforeCap.coerceAtMost(MAX_OFFLINE_MILLIS)
        val hours = elapsed / HOUR_MILLIS
        if (hours == 0L) return pet
        val awakeHours = minOf(hours, (pet.needs.energy + 1L) / 2L).toInt()
        val sleepHours = (hours - awakeHours).toInt()
        val nextNeeds = pet.needs.copy(
            satiety = pet.needs.satiety - 3 * awakeHours,
            energy = pet.needs.energy - 2 * awakeHours + 10 * sleepHours,
            happiness = pet.needs.happiness - awakeHours,
        ).clamped()
        val newLastUpdated = if (elapsedBeforeCap > MAX_OFFLINE_MILLIS) nowMillis else pet.lastUpdated + hours * HOUR_MILLIS
        return pet.copy(needs = nextNeeds, lastUpdated = newLastUpdated, version = pet.version + 1)
    }

    fun feed(pet: Pet): PetActionResult {
        if (pet.stage != LifeStage.BABY) return PetActionResult.Rejected(Rejection.STILL_EGG)
        if (pet.needs.energy == 0) return PetActionResult.Rejected(Rejection.SLEEPING)
        if (!pet.hasFood) return PetActionResult.Rejected(Rejection.NO_FOOD)
        return PetActionResult.Success(pet.copy(
            needs = pet.needs.copy(satiety = (pet.needs.satiety + 25).coerceAtMost(100)).clamped(),
            hasFood = false,
            version = pet.version + 1,
        ))
    }

    fun rename(pet: Pet, name: String): PetActionResult {
        if (pet.stage != LifeStage.BABY) return PetActionResult.Rejected(Rejection.STILL_EGG)
        if (name.isBlank()) return PetActionResult.Rejected(Rejection.NAME_REQUIRED)
        return PetActionResult.Success(pet.copy(name = name.trim().take(24), version = pet.version + 1))
    }

    fun play(pet: Pet): PetActionResult {
        if (pet.stage != LifeStage.BABY) return PetActionResult.Rejected(Rejection.STILL_EGG)
        if (pet.needs.energy == 0) return PetActionResult.Rejected(Rejection.SLEEPING)
        if (pet.needs.energy < 10) return PetActionResult.Rejected(Rejection.TOO_TIRED)
        return PetActionResult.Success(pet.copy(
            needs = pet.needs.copy(energy = pet.needs.energy - 10, happiness = pet.needs.happiness + 20).clamped(),
            version = pet.version + 1,
        ))
    }
}
