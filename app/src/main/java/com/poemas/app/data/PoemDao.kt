package com.poemas.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface PoemDao {

    @Query("SELECT * FROM poems WHERE bookId IS NULL ORDER BY createdAtMillis DESC")
    fun observeIndividualPoems(): Flow<List<PoemEntity>>

    @Query("SELECT * FROM poems WHERE bookId = :bookId ORDER BY createdAtMillis ASC")
    fun observePoemsInBook(bookId: Long): Flow<List<PoemEntity>>

    @Query("SELECT * FROM poems WHERE bookId IS NULL AND title LIKE '%' || :query || '%' ORDER BY createdAtMillis DESC")
    fun observeIndividualPoemsByTitle(query: String): Flow<List<PoemEntity>>

    @Query("SELECT * FROM poems WHERE title LIKE '%' || :query || '%' ORDER BY createdAtMillis DESC")
    fun observeByTitle(query: String): Flow<List<PoemEntity>>

    @Query("SELECT * FROM poems ORDER BY createdAtMillis DESC")
    fun observeAll(): Flow<List<PoemEntity>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(poem: PoemEntity): Long

    @Update
    suspend fun update(poem: PoemEntity)

    @Query("DELETE FROM poems WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("UPDATE poems SET bookId = :bookId WHERE id = :poemId")
    suspend fun assignPoemToBook(poemId: Long, bookId: Long?)

    @Query("UPDATE poems SET bookId = NULL WHERE bookId = :bookId")
    suspend fun removePoemsFromBook(bookId: Long)
}
