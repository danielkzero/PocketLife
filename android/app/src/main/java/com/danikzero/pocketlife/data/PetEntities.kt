package com.danikzero.pocketlife.data

import androidx.room.Entity
import androidx.room.ColumnInfo
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Embedded
import androidx.room.PrimaryKey
import androidx.room.Relation
import com.danikzero.pocketlife.engine.LifeStage
import com.danikzero.pocketlife.engine.Needs
import com.danikzero.pocketlife.engine.Pet

@Entity(tableName = "pets")
data class PetEntity(
    @PrimaryKey val id: String,
    val speciesId: String,
    val name: String,
    val stage: String,
    val bornAt: Long,
    val lastUpdated: Long,
    val version: Long,
)

@Entity(
    tableName = "needs",
    foreignKeys = [ForeignKey(entity = PetEntity::class, parentColumns = ["id"], childColumns = ["petId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("petId")],
)
data class NeedsEntity(
    @PrimaryKey val petId: String,
    val satiety: Int,
    val energy: Int,
    val happiness: Int,
    val hygiene: Int,
    val health: Int,
)

@Entity(
    tableName = "inventory",
    primaryKeys = ["petId", "itemId"],
    foreignKeys = [ForeignKey(entity = PetEntity::class, parentColumns = ["id"], childColumns = ["petId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("petId")],
)
data class InventoryEntity(val petId: String, val itemId: String, val quantity: Int)

@Entity(
    tableName = "exploration",
    foreignKeys = [ForeignKey(entity = PetEntity::class, parentColumns = ["id"], childColumns = ["petId"], onDelete = ForeignKey.CASCADE)],
)
data class ExplorationEntity(
    @PrimaryKey val petId: String,
    val progress: Int,
    val target: Int,
    val success: Boolean,
    val clueSent: Boolean,
    val status: String,
    val encounterId: String?,
    val lootId: String?,
    val pendingSteps: Long,
    val stepBaseline: Long?,
    val bootMarker: Int?,
)

@Entity(
    tableName = "encounters",
    foreignKeys = [ForeignKey(entity = PetEntity::class, parentColumns = ["id"], childColumns = ["petId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("petId", "status")],
)
data class EncounterEntity(
    @PrimaryKey val id: String,
    val petId: String,
    val status: String,
    val lootId: String,
    val createdAt: Long,
    val claimedAt: Long?,
    @ColumnInfo(defaultValue = "0") val investigationTarget: Int,
    @ColumnInfo(defaultValue = "0") val investigationAttempts: Int,
    @ColumnInfo(defaultValue = "0") val investigationFound: Boolean,
    val lastFeedback: String?,
)

@Entity(
    tableName = "events",
    foreignKeys = [ForeignKey(entity = PetEntity::class, parentColumns = ["id"], childColumns = ["petId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("petId", "createdAt")],
)
data class GameEventEntity(
    @PrimaryKey val id: String,
    val petId: String,
    val type: String,
    val payloadVersion: Int,
    val payload: String,
    val createdAt: Long,
)

@Entity(
    tableName = "manual_expeditions",
    foreignKeys = [ForeignKey(entity = PetEntity::class, parentColumns = ["id"], childColumns = ["petId"], onDelete = ForeignKey.CASCADE)],
)
data class ManualExpeditionEntity(
    @PrimaryKey val petId: String,
    val lastStartedAt: Long,
    val encounterId: String?,
)

@Entity(
    tableName = "habitat_structures",
    foreignKeys = [ForeignKey(entity = PetEntity::class, parentColumns = ["id"], childColumns = ["petId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index(value = ["petId", "structureId"], unique = true)],
)
data class HabitatStructureEntity(
    @PrimaryKey val id: String,
    val petId: String,
    val structureId: String,
    val builtAt: Long,
    val gridX: Int?,
    val gridY: Int?,
)

data class PetWithNeeds(
    @Embedded val pet: PetEntity,
    @Relation(parentColumn = "id", entityColumn = "petId") val needs: NeedsEntity?,
    @Relation(parentColumn = "id", entityColumn = "petId") val inventory: List<InventoryEntity>,
) {
    fun toDomain() = Pet(
        id = pet.id,
        speciesId = pet.speciesId,
        name = pet.name,
        stage = LifeStage.valueOf(pet.stage),
        bornAt = pet.bornAt,
        lastUpdated = pet.lastUpdated,
        version = pet.version,
        needs = needs?.let { Needs(it.satiety, it.energy, it.happiness, it.hygiene, it.health) } ?: Needs(),
        hasFood = inventory.any { it.itemId == "starter_food" && it.quantity > 0 },
    )
}

fun Pet.toEntities() = Triple(
    PetEntity(id, speciesId, name, stage.name, bornAt, lastUpdated, version),
    NeedsEntity(id, needs.satiety, needs.energy, needs.happiness, needs.hygiene, needs.health),
    InventoryEntity(id, "starter_food", if (hasFood) 1 else 0),
)
