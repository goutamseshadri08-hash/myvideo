package com.myvtube.app.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface VideoDao {
    @Query("SELECT * FROM videos WHERE isHidden = 0 ORDER BY addedAt DESC")
    fun getAllVideos(): Flow<List<VideoItem>>

    @Query("SELECT * FROM videos WHERE isHidden = 1 ORDER BY addedAt DESC")
    fun getHiddenVideos(): Flow<List<VideoItem>>

    @Query("SELECT * FROM videos WHERE isFavorite = 1 AND isHidden = 0 ORDER BY addedAt DESC")
    fun getFavoriteVideos(): Flow<List<VideoItem>>

    @Query("SELECT * FROM videos WHERE isWatchLater = 1 AND isHidden = 0 ORDER BY addedAt DESC")
    fun getWatchLaterVideos(): Flow<List<VideoItem>>

    @Query("SELECT * FROM videos WHERE lastWatchedAt > 0 AND isHidden = 0 ORDER BY lastWatchedAt DESC")
    fun getWatchHistory(): Flow<List<VideoItem>>

    @Query("SELECT * FROM videos WHERE offlineStatus = 'READY' AND isHidden = 0 ORDER BY addedAt DESC")
    fun getOfflineVideos(): Flow<List<VideoItem>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(video: VideoItem): Long

    @Update
    suspend fun update(video: VideoItem)

    @Delete
    suspend fun delete(video: VideoItem)

    @Query("UPDATE videos SET lastPositionMs = :positionMs, durationMs = :durationMs, lastWatchedAt = :watchedAt WHERE id = :id")
    suspend fun updatePlaybackProgress(id: Long, positionMs: Long, durationMs: Long, watchedAt: Long)

    @Query("UPDATE videos SET isFavorite = :isFavorite WHERE id = :id")
    suspend fun setFavorite(id: Long, isFavorite: Boolean)

    @Query("UPDATE videos SET isWatchLater = :isWatchLater WHERE id = :id")
    suspend fun setWatchLater(id: Long, isWatchLater: Boolean)

    @Query("UPDATE videos SET isHidden = :isHidden WHERE id = :id")
    suspend fun setHidden(id: Long, isHidden: Boolean)

    @Query("UPDATE videos SET offlinePath = :offlinePath, offlineStatus = :offlineStatus WHERE id = :id")
    suspend fun updateOfflineState(id: Long, offlinePath: String?, offlineStatus: String)

    // People & Face Tagging
    @Query("SELECT * FROM people ORDER BY name ASC")
    fun getAllPeople(): Flow<List<PersonEntity>>

    @Query("SELECT * FROM people ORDER BY name ASC")
    suspend fun getAllPeopleOnce(): List<PersonEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPerson(person: PersonEntity): Long

    @Delete
    suspend fun deletePerson(person: PersonEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun linkVideoToPerson(crossRef: VideoPersonCrossRef)

    @Query("DELETE FROM video_person_cross_ref WHERE videoId = :videoId AND personId = :personId")
    suspend fun unlinkVideoFromPerson(videoId: Long, personId: Long)

    @Query(
        "SELECT v.* FROM videos v INNER JOIN video_person_cross_ref vp ON v.id = vp.videoId " +
            "WHERE vp.personId = :personId ORDER BY v.addedAt DESC"
    )
    fun getVideosForPerson(personId: Long): Flow<List<VideoItem>>

    @Query(
        "SELECT p.* FROM people p INNER JOIN video_person_cross_ref vp ON p.id = vp.personId " +
            "WHERE vp.videoId = :videoId ORDER BY p.name ASC"
    )
    fun getPeopleForVideo(videoId: Long): Flow<List<PersonEntity>>

    @Query("SELECT * FROM video_person_cross_ref")
    fun getAllVideoPersonLinks(): Flow<List<VideoPersonCrossRef>>
}
