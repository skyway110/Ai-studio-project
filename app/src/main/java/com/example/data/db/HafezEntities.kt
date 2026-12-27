package com.example.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "saved_fortunes")
data class SavedFortuneEntity(
    @PrimaryKey val id: String,
    val poemId: String,
    val intentionCategoryId: String,
    val generalInterpretation: String,
    val mainMessage: String,
    val intentionInterpretation: String,
    val positiveSigns: String,
    val warnings: String,
    val recommendation: String,
    val note: String = "",
    val favorite: Boolean = false,
    val source: String = "random",
    val generatedByAi: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "favorite_poems")
data class FavoritePoemEntity(
    @PrimaryKey val poemId: String,
    val createdAtMillis: Long = System.currentTimeMillis()
)
