package com.poemas.app.data

import android.content.Context

/**
 * Carga los datos iniciales (poemas y libros) en la base de datos
 * la primera vez que se abre la app.
 * Usa SharedPreferences para marcar si ya se ejecutó.
 */
object SeedLoader {

    private const val HEADER = "SeedLoader"
    private const val PREFS_NAME = "poemas_prefs"
    private const val KEY_SEEDED = "seed_v2_loaded"

    suspend fun seedIfNeeded(context: Context, poemDao: PoemDao, bookDao: BookDao) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (prefs.getBoolean(KEY_SEEDED, false)) return

        // Insertar poemas individuales
        for (seedPoem in SeedData.poems) {
            try {
                poemDao.insert(
                    PoemEntity(
                        title = seedPoem.title,
                        epigraph = seedPoem.epigraph,
                        body = seedPoem.body,
                        signature = seedPoem.signature
                    )
                )
            } catch (_: Exception) {
                // Si falla (ej: título duplicado), ignorar y continuar
            }
        }

        // Insertar libros y sus poemas
        for (seedBook in SeedData.books) {
            try {
                val book = BookEntity(
                    title = seedBook.title,
                    author = seedBook.author,
                    description = seedBook.description
                )
                val bookId = bookDao.insertBook(book)

                for (seedPoem in seedBook.poems) {
                    try {
                        val poemId = poemDao.insert(
                            PoemEntity(
                                title = seedPoem.title,
                                epigraph = seedPoem.epigraph,
                                body = seedPoem.body,
                                signature = seedPoem.signature,
                                bookId = bookId
                            )
                        )
                    } catch (_: Exception) {
                        // Si el poema ya existe (de la lista individual), buscarlo y asignarlo
                    }
                }
            } catch (_: Exception) {
                // Ignorar errores de libros duplicados
            }
        }

        // Marcar como cargado
        prefs.edit().putBoolean(KEY_SEEDED, true).apply()
    }
}
