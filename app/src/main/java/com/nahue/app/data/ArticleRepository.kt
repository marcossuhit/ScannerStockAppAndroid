package com.nahue.app.data

import com.nahue.app.data.local.ArticleCodeEntity
import com.nahue.app.data.local.ArticleDao
import com.nahue.app.data.local.ArticleEntity
import com.nahue.app.data.local.ArticleWithCodes
import com.nahue.app.model.Article
import com.nahue.app.model.ArticleCode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class ArticleRepository(private val dao: ArticleDao) {
    val articles: Flow<List<Article>> = dao.observeArticles().map { entities ->
        entities.map { it.toDomain() }
    }

    fun searchArticles(query: String): Flow<List<Article>> =
        dao.searchArticles("%${query.trim()}%").map { results ->
            results.map { it.toDomain() }
        }

    suspend fun findArticleByCode(code: String): Article? =
        dao.findArticleByCode(code)?.toDomain()

    suspend fun saveArticle(
        id: Long?,
        barcode: String,
        name: String,
        description: String,
        stock: Int,
        price: Double,
        price24Hours: Double
    ): Long {
        val now = System.currentTimeMillis()
        return if (id == null) {
            val articleId = dao.insertArticle(
                ArticleEntity(
                    name = name,
                    description = description,
                    stock = stock,
                    price = price,
                    price24Hours = price24Hours,
                    createdAt = now,
                    updatedAt = now
                )
            )
            dao.insertCode(
                ArticleCodeEntity(
                    articleId = articleId,
                    code = barcode,
                    createdAt = now
                )
            )
            articleId
        } else {
            val existing = dao.getArticleById(id) ?: return id
            dao.updateArticle(
                existing.article.copy(
                    name = name,
                    description = description,
                    stock = stock,
                    price = price,
                    price24Hours = price24Hours,
                    updatedAt = now
                )
            )
            if (existing.codes.none { it.code == barcode }) {
                dao.insertCode(
                    ArticleCodeEntity(
                        articleId = id,
                        code = barcode,
                        createdAt = now
                    )
                )
            }
            id
        }
    }

    suspend fun attachCodeToArticle(articleId: Long, barcode: String) {
        val now = System.currentTimeMillis()
        val existing = dao.getArticleById(articleId) ?: return
        if (existing.codes.any { it.code == barcode }) return

        dao.insertCode(
            ArticleCodeEntity(
                articleId = articleId,
                code = barcode,
                createdAt = now
            )
        )
        dao.updateArticle(existing.article.copy(updatedAt = now))
    }

    suspend fun deleteArticle(id: Long) {
        dao.deleteArticleById(id)
    }

    suspend fun deleteCode(codeId: Long) {
        dao.deleteCodeById(codeId)
    }

    private fun ArticleWithCodes.toDomain(): Article =
        Article(
            id = article.id,
            name = article.name,
            description = article.description,
            stock = article.stock,
            price = article.price,
            price24Hours = article.price24Hours,
            codes = codes.map { it.toDomain() },
            createdAt = article.createdAt,
            updatedAt = article.updatedAt
        )

    private fun ArticleCodeEntity.toDomain(): ArticleCode =
        ArticleCode(
            id = id,
            articleId = articleId,
            code = code,
            createdAt = createdAt
        )
}
