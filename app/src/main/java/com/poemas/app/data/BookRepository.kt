package com.poemas.app.data

import kotlinx.coroutines.flow.Flow

class BookRepository(
    private val bookDao: BookDao,
    private val poemDao: PoemDao
) {

    fun observeBooks(query: String = ""): Flow<List<BookEntity>> {
        return if (query.isBlank()) {
            bookDao.getAllBooks()
        } else {
            bookDao.searchBooks(query)
        }
    }

    fun observePoemsInBook(bookId: Long): Flow<List<PoemEntity>> {
        return poemDao.observePoemsInBook(bookId)
    }

    suspend fun getBookById(bookId: Long): BookEntity? {
        return bookDao.getBookById(bookId)
    }

    suspend fun addBook(title: String, author: String, description: String = ""): Result<BookEntity> {
        return try {
            val book = BookEntity(
                title = title.trim(),
                author = author.trim(),
                description = description.trim()
            )
            val id = bookDao.insertBook(book)
            Result.success(book.copy(id = id))
        } catch (e: Exception) {
            Result.failure(Exception("Error al crear el libro: ${e.message}"))
        }
    }

    suspend fun updateBook(book: BookEntity): Result<Unit> {
        return try {
            val updatedBook = book.copy(updatedAt = java.util.Date())
            bookDao.updateBook(updatedBook)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(Exception("Error al actualizar el libro: ${e.message}"))
        }
    }

    suspend fun deleteBook(book: BookEntity): Result<Unit> {
        return try {
            // Primero desasignar todos los poemas del libro
            poemDao.removePoemsFromBook(book.id)
            // Luego eliminar el libro
            bookDao.deleteBook(book)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(Exception("Error al eliminar el libro: ${e.message}"))
        }
    }

    suspend fun addPoemToBook(poemId: Long, bookId: Long): Result<Unit> {
        return try {
            poemDao.assignPoemToBook(poemId, bookId)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(Exception("Error al agregar poema al libro: ${e.message}"))
        }
    }

    suspend fun removePoemFromBook(poemId: Long): Result<Unit> {
        return try {
            poemDao.assignPoemToBook(poemId, null) // null para quitar del libro
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(Exception("Error al quitar poema del libro: ${e.message}"))
        }
    }

    suspend fun getPoemCountInBook(bookId: Long): Int {
        return bookDao.getPoemCountInBook(bookId)
    }
}