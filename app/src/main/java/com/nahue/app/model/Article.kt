package com.nahue.app.model

data class Article(
    val id: Long,
    val name: String,
    val description: String,
    val stock: Int,
    val price: Double,
    val price24Hours: Double,
    val codes: List<ArticleCode>,
    val createdAt: Long,
    val updatedAt: Long
)
