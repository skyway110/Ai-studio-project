package com.example.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface HafezDao {
    @Query("SELECT * FROM saved_fortunes ORDER BY createdAtMillis DESC")
    fun observeAllFortunes(): Flow<List<SavedFortuneEntity>>

    @Query("SELECT * FROM favorite_poems ORDER BY createdAtMillis DESC")
    fun observeFavoritePoems(): Flow<List<FavoritePoemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFortune(fortune: SavedFortuneEntity)

    @Query("UPDATE saved_fortunes SET note = :note, updatedAtMillis = :updatedAt WHERE id = :id")
    suspend fun updateFortuneNote(id: String, note: String, updatedAt: Long)

    @Query("UPDATE saved_fortunes SET favorite = :favorite, updatedAtMillis = :updatedAt WHERE id = :id")
    suspend fun updateFortuneFavorite(id: String, favorite: Boolean, updatedAt: Long)

    @Query("DELETE FROM saved_fortunes WHERE id = :id")
    suspend fun deleteFortune(id: String)

    @Query("DELETE FROM saved_fortunes")
    suspend fun clearHistory()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addFavoritePoem(entity: FavoritePoemEntity)

    @Query("DELETE FROM favorite_poems WHERE poemId = :poemId")
    suspend fun removeFavoritePoem(poemId: String)
}
