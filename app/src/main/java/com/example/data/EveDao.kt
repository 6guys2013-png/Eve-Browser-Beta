package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface EveDao {

    // Offline Reading Mode Articles
    @Query("SELECT * FROM offline_articles ORDER BY savedAt DESC")
    fun observeOfflineArticles(): Flow<List<OfflineArticleEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM offline_articles WHERE url = :url)")
    fun observeIsSavedOffline(url: String): Flow<Boolean>

    @Query("SELECT * FROM offline_articles WHERE url = :url LIMIT 1")
    suspend fun getOfflineArticleByUrl(url: String): OfflineArticleEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertOfflineArticle(article: OfflineArticleEntity)

    @Query("DELETE FROM offline_articles WHERE id = :id")
    suspend fun deleteOfflineArticle(id: Long)

    // Bookmarks
    @Query("SELECT * FROM bookmarks ORDER BY createdAt DESC")
    fun observeBookmarks(): Flow<List<BookmarkEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBookmark(bookmark: BookmarkEntity)

    @Query("DELETE FROM bookmarks WHERE url = :url")
    suspend fun deleteBookmarkByUrl(url: String)

    @Query("DELETE FROM bookmarks WHERE id = :id")
    suspend fun deleteBookmarkById(id: Long)

    // History
    @Query("SELECT * FROM history ORDER BY visitedAt DESC LIMIT 120")
    fun observeHistory(): Flow<List<HistoryEntity>>

    @Insert
    suspend fun insertHistory(entry: HistoryEntity)

    @Query("DELETE FROM history WHERE id = :id")
    suspend fun deleteHistoryItem(id: Long)

    @Query("DELETE FROM history")
    suspend fun clearHistory()
}
