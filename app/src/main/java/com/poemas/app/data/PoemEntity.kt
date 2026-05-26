package com.poemas.app.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "poems",
    indices = [Index(value = ["title"], unique = true)]
)
data class PoemEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val title: String,
    val epigraph: String,
    val body: String,
    val signature: String,
    val bookId: Long? = null, // ID del libro al que pertenece (null si es poema individual)
    val createdAtMillis: Long = System.currentTimeMillis()
)
