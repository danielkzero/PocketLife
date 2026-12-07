package com.danikzero.pocketlife.engine

import kotlinx.coroutines.flow.Flow

interface PetStore {
    fun observePet(): Flow<Pet?>
    suspend fun loadOrCreate(): Pet
    suspend fun hatch(name: String): PetActionResult
    suspend fun rename(name: String): PetActionResult
    suspend fun feed(): PetActionResult
    suspend fun play(): PetActionResult
    suspend fun refresh(): Pet
}
