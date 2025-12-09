package com.nahue.app.data.local

import androidx.room.Embedded
import androidx.room.Relation

data class ArticleWithCodes(
    @Embedded val article: ArticleEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "article_id"
    )
    val codes: List<ArticleCodeEntity>
)
