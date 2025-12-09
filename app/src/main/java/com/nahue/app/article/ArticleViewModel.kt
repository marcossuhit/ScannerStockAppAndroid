package com.nahue.app.article

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.nahue.app.data.ArticleRepository
import com.nahue.app.data.local.AppDatabase
import com.nahue.app.model.Article
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ArticleViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = ArticleRepository(
        AppDatabase.getInstance(application).articleDao()
    )

    val articles: StateFlow<List<Article>> = repository.articles.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    fun saveArticle(
        id: Long?,
        barcode: String,
        name: String,
        description: String,
        stock: Int,
        price: Double,
        price24Hours: Double
    ) {
        viewModelScope.launch {
            repository.saveArticle(
                id = id,
                barcode = barcode,
                name = name,
                description = description,
                stock = stock,
                price = price,
                price24Hours = price24Hours
            )
        }
    }

    fun deleteArticle(id: Long) {
        viewModelScope.launch {
            repository.deleteArticle(id)
        }
    }

    fun attachCodeToArticle(articleId: Long, code: String) {
        viewModelScope.launch {
            repository.attachCodeToArticle(articleId, code)
        }
    }

    fun deleteCode(codeId: Long) {
        viewModelScope.launch {
            repository.deleteCode(codeId)
        }
    }

    fun searchArticles(query: String) = repository.searchArticles(query)
}
