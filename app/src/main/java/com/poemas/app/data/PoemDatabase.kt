package com.poemas.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(entities = [PoemEntity::class, BookEntity::class], version = 2, exportSchema = false)
@TypeConverters(Converters::class)
abstract class PoemDatabase : RoomDatabase() {

    abstract fun poemDao(): PoemDao
    abstract fun bookDao(): BookDao

    companion object {
        // Migración de versión 1 a 2: Agregar tabla books y columna bookId a poems
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(database: SupportSQLiteDatabase) {
                // Crear tabla books
                database.execSQL("""
                    CREATE TABLE books (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        title TEXT NOT NULL,
                        author TEXT NOT NULL,
                        description TEXT NOT NULL DEFAULT '',
                        createdAt INTEGER NOT NULL,
                        updatedAt INTEGER NOT NULL
                    )
                """)
                
                // Agregar columna bookId a poems
                database.execSQL("ALTER TABLE poems ADD COLUMN bookId INTEGER")
                database.execSQL("CREATE INDEX index_poems_bookId ON poems(bookId)")
            }
        }

        @Volatile
        private var INSTANCE: PoemDatabase? = null

        fun getInstance(context: Context): PoemDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    PoemDatabase::class.java,
                    "poemas_db"
                )
                .addMigrations(MIGRATION_1_2)
                .fallbackToDestructiveMigration() // Como respaldo, pero preferimos usar migración
                .build().also { INSTANCE = it }
            }
        }
    }
}
