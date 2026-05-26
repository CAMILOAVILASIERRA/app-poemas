package com.poemas.app.data

import kotlinx.coroutines.flow.Flow

class PoemRepository(private val dao: PoemDao) {

    fun observeIndividualPoems(query: String = ""): Flow<List<PoemEntity>> {
        return if (query.isBlank()) {
            dao.observeIndividualPoems()
        } else {
            dao.observeIndividualPoemsByTitle(query.trim())
        }
    }

    fun observePoems(query: String): Flow<List<PoemEntity>> {
        return if (query.isBlank()) {
            dao.observeAll()
        } else {
            dao.observeByTitle(query.trim())
        }
    }

    suspend fun addPoem(poem: PoemEntity): Result<Long> {
        return runCatching { dao.insert(poem) }
    }

    suspend fun updatePoem(poem: PoemEntity): Result<Unit> {
        return runCatching { dao.update(poem) }
    }

    suspend fun deletePoem(id: Long): Result<Unit> {
        return runCatching { dao.deleteById(id) }
    }
}
