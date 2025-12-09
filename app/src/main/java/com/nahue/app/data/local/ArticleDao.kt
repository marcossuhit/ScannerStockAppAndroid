package com.nahue.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ArticleDao {
    @Transaction
    @Query("SELECT * FROM articles ORDER BY updated_at DESC")
    fun observeArticles(): Flow<List<ArticleWithCodes>>

    @Transaction
    @Query("SELECT * FROM articles WHERE name LIKE :query OR description LIKE :query ORDER BY name COLLATE NOCASE")
    fun searchArticles(query: String): Flow<List<ArticleWithCodes>>

    @Transaction
    @Query("SELECT * FROM articles WHERE id = :id")
    suspend fun getArticleById(id: Long): ArticleWithCodes?

    @Transaction
    @Query(
        "SELECT a.* FROM articles a INNER JOIN article_codes c ON c.article_id = a.id WHERE c.code = :code LIMIT 1"
    )
    suspend fun findArticleByCode(code: String): ArticleWithCodes?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertArticle(article: ArticleEntity): Long

    @Update
    suspend fun updateArticle(article: ArticleEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCode(code: ArticleCodeEntity): Long

    @Query("DELETE FROM article_codes WHERE id = :id")
    suspend fun deleteCodeById(id: Long)

    @Query("DELETE FROM article_codes WHERE article_id = :articleId")
    suspend fun deleteCodesByArticle(articleId: Long)

    @Query("DELETE FROM articles WHERE id = :id")
    suspend fun deleteArticleById(id: Long)
}
