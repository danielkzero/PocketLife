package com.danikzero.pocketlife.data

import androidx.room.withTransaction
import com.danikzero.pocketlife.engine.ExplorationRules
import com.danikzero.pocketlife.engine.ExplorationState
import com.danikzero.pocketlife.engine.ExplorationStatus
import com.danikzero.pocketlife.engine.ExplorationUpdate
import com.danikzero.pocketlife.engine.InvestigationProgress
import com.danikzero.pocketlife.engine.InvestigationRules
import com.danikzero.pocketlife.engine.InvestigationStatus
import com.danikzero.pocketlife.engine.GameClock
import com.danikzero.pocketlife.engine.RandomSource
import com.danikzero.pocketlife.engine.SystemRandomSource
import java.util.UUID

class ExplorationRepository(
    private val database: PocketLifeDatabase,
    private val clock: GameClock,
    private val random: RandomSource = SystemRandomSource,
) {
    private val dao = database.explorationDao()

    suspend fun loadOrCreate(petId: String): ExplorationState = database.withTransaction {
        dao.getState(petId)?.toDomain() ?: ExplorationRules.begin(random).also { dao.putState(it.toEntity(petId)) }
    }

    suspend fun inventory(petId: String): List<InventoryEntity> = dao.getInventory(petId)

    suspend fun investigation(petId: String): InvestigationProgress? {
        val id = dao.getState(petId)?.encounterId ?: return null
        return dao.getEncounter(id)?.toDomain()
    }

    suspend fun startInvestigation(petId: String): InvestigationProgress? = database.withTransaction {
        val id = dao.getState(petId)?.encounterId ?: return@withTransaction null
        dao.startInvestigation(id)
        dao.getEncounter(id)?.toDomain()
    }

    suspend fun guessInvestigation(petId: String, location: Int): InvestigationProgress? = database.withTransaction {
        val id = dao.getState(petId)?.encounterId ?: return@withTransaction null
        val encounter = dao.getEncounter(id) ?: return@withTransaction null
        val updated = InvestigationRules.guess(encounter.toDomain(), location)
        if (updated == encounter.toDomain()) return@withTransaction updated
        dao.updateInvestigation(
            id = id,
            status = updated.status.name,
            attempts = updated.attempts,
            found = updated.found,
            feedback = updated.feedback?.name.orEmpty(),
        )
        dao.getEncounter(id)?.toDomain()
    }

    suspend fun recordSensorValue(petId: String, cumulativeSteps: Long, bootCount: Int): ExplorationUpdate = database.withTransaction {
        val entity = dao.getState(petId) ?: ExplorationRules.begin(random).toEntity(petId)
        val state = entity.toDomain()
        val baseline = entity.stepBaseline
        if (baseline == null || entity.bootMarker == null || entity.bootMarker != bootCount || cumulativeSteps < baseline) {
            dao.putState(entity.copy(stepBaseline = cumulativeSteps, bootMarker = bootCount))
            return@withTransaction ExplorationUpdate(state)
        }
        val delta = cumulativeSteps - baseline
        if (delta <= 0) return@withTransaction ExplorationUpdate(state)
        val update = ExplorationRules.addSteps(state, delta, random)
        dao.putState(update.state.toEntity(petId).copy(stepBaseline = cumulativeSteps, bootMarker = bootCount))
        persistEvents(petId, update)
        update
    }

    suspend fun addSteps(petId: String, steps: Long): ExplorationUpdate = database.withTransaction {
        val state = dao.getState(petId)?.toDomain() ?: ExplorationRules.begin(random)
        val update = ExplorationRules.addSteps(state, steps, random)
        persistUpdate(petId, update)
        update
    }

    suspend fun claimReady(petId: String): Boolean = database.withTransaction {
        val state = dao.getState(petId)?.toDomain() ?: return@withTransaction false
        val encounterId = state.encounterId ?: return@withTransaction false
        val lootId = state.lootId ?: return@withTransaction false
        if (state.status != ExplorationStatus.READY || dao.claimEncounter(encounterId, clock.nowMillis()) != 1) return@withTransaction false
        dao.addLoot(petId, lootId)
        val update = ExplorationRules.claim(state, random)
        persistUpdate(petId, update)
        true
    }

    private suspend fun persistUpdate(petId: String, update: ExplorationUpdate) {
        val previous = dao.getState(petId)
        dao.putState(update.state.toEntity(petId).copy(stepBaseline = previous?.stepBaseline, bootMarker = previous?.bootMarker))
        persistEvents(petId, update)
    }

    private suspend fun persistEvents(petId: String, update: ExplorationUpdate) {
        if (update.newClues > 0) dao.insertEvent(GameEventEntity(UUID.randomUUID().toString(), petId, "clue_available", 1, "{}", clock.nowMillis()))
        if (update.newEncounters > 0) {
            val id = update.state.encounterId ?: return
            val lootId = update.state.lootId ?: return
            dao.insertEncounter(
                EncounterEntity(
                    id, petId, "READY", lootId, clock.nowMillis(), null,
                    InvestigationRules.target(random), 0, false, null,
                ),
            )
            dao.insertEvent(GameEventEntity(UUID.randomUUID().toString(), petId, "encounter_ready", 1, "{}", clock.nowMillis()))
        }
    }

    private fun ExplorationEntity.toDomain() = ExplorationState(
        progress, target, success, clueSent, ExplorationStatus.valueOf(status), encounterId, lootId, pendingSteps,
    )

    private fun EncounterEntity.toDomain() = InvestigationProgress(
        encounterId = id,
        status = InvestigationStatus.valueOf(status),
        target = investigationTarget,
        attempts = investigationAttempts,
        found = investigationFound,
        feedback = lastFeedback?.takeIf { it.isNotEmpty() }?.let(com.danikzero.pocketlife.engine.SearchFeedback::valueOf),
    )

    private fun ExplorationState.toEntity(petId: String) = ExplorationEntity(
        petId, progress, target, success, clueSent, status.name, encounterId, lootId, pendingSteps, null, null,
    )
}
