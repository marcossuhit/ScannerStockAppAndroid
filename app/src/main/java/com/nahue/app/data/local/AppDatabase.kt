package com.nahue.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(entities = [ArticleEntity::class, ArticleCodeEntity::class], version = 3, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun articleDao(): ArticleDao

    companion object {
        @Volatile
        private var instance: AppDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE articles ADD COLUMN name TEXT NOT NULL DEFAULT ''")
                database.execSQL("ALTER TABLE articles ADD COLUMN description TEXT NOT NULL DEFAULT ''")
                database.execSQL("ALTER TABLE articles ADD COLUMN stock INTEGER NOT NULL DEFAULT 0")
                database.execSQL("ALTER TABLE articles ADD COLUMN price REAL NOT NULL DEFAULT 0.0")
                database.execSQL("ALTER TABLE articles ADD COLUMN price_24h REAL NOT NULL DEFAULT 0.0")
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS article_codes (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        article_id INTEGER NOT NULL,
                        code TEXT NOT NULL,
                        created_at INTEGER NOT NULL,
                        FOREIGN KEY(article_id) REFERENCES articles(id) ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                database.execSQL("CREATE INDEX IF NOT EXISTS index_article_codes_article_id ON article_codes(article_id)")
                database.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_article_codes_code ON article_codes(code)")

                database.execSQL(
                    """
                    INSERT OR IGNORE INTO article_codes(article_id, code, created_at)
                    SELECT id, barcode, COALESCE(scannedAt, strftime('%s','now') * 1000)
                    FROM articles
                    WHERE barcode IS NOT NULL AND barcode != ''
                    """.trimIndent()
                )

                database.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS articles_new (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        description TEXT NOT NULL,
                        stock INTEGER NOT NULL,
                        price REAL NOT NULL,
                        price_24h REAL NOT NULL,
                        created_at INTEGER NOT NULL,
                        updated_at INTEGER NOT NULL
                    )
                    """.trimIndent()
                )

                database.execSQL(
                    """
                    INSERT INTO articles_new(id, name, description, stock, price, price_24h, created_at, updated_at)
                    SELECT id,
                           name,
                           description,
                           stock,
                           price,
                           price_24h,
                           COALESCE(scannedAt, strftime('%s','now') * 1000),
                           COALESCE(scannedAt, strftime('%s','now') * 1000)
                    FROM articles
                    """.trimIndent()
                )

                database.execSQL("DROP TABLE articles")
                database.execSQL("ALTER TABLE articles_new RENAME TO articles")
            }
        }

        fun getInstance(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "nahue-db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                    .also { instance = it }
            }
    }
}
