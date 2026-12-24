package com.myvtube.app.data

import kotlinx.coroutines.flow.Flow

class VideoRepository(private val dao: VideoDao) {
    val allVideos: Flow<List<VideoItem>> = dao.getAllVideos()
    val hiddenVideos: Flow<List<VideoItem>> = dao.getHiddenVideos()
    val favoriteVideos: Flow<List<VideoItem>> = dao.getFavoriteVideos()
    val watchLaterVideos: Flow<List<VideoItem>> = dao.getWatchLaterVideos()
    val watchHistory: Flow<List<VideoItem>> = dao.getWatchHistory()
    val offlineVideos: Flow<List<VideoItem>> = dao.getOfflineVideos()
    val allPeople: Flow<List<PersonEntity>> = dao.getAllPeople()
    val allVideoPersonLinks: Flow<List<VideoPersonCrossRef>> = dao.getAllVideoPersonLinks()

    suspend fun getAllPeopleOnce(): List<PersonEntity> = dao.getAllPeopleOnce()

    suspend fun addPerson(person: PersonEntity): Long = dao.insertPerson(person)

    suspend fun deletePerson(person: PersonEntity) = dao.deletePerson(person)

    suspend fun linkVideoToPerson(videoId: Long, personId: Long) =
        dao.linkVideoToPerson(VideoPersonCrossRef(videoId, personId))

    suspend fun unlinkVideoFromPerson(videoId: Long, personId: Long) =
        dao.unlinkVideoFromPerson(videoId, personId)

    fun getPeopleForVideo(videoId: Long): Flow<List<PersonEntity>> = dao.getPeopleForVideo(videoId)

    suspend fun addVideo(video: VideoItem): Long = dao.insert(video)

    suspend fun updateVideo(video: VideoItem) = dao.update(video)

    suspend fun deleteVideo(video: VideoItem) = dao.delete(video)

    suspend fun updateProgress(id: Long, positionMs: Long, durationMs: Long) {
        dao.updatePlaybackProgress(id, positionMs, durationMs, System.currentTimeMillis())
    }

    suspend fun toggleFavorite(video: VideoItem) {
        dao.setFavorite(video.id, !video.isFavorite)
    }

    suspend fun toggleWatchLater(video: VideoItem) {
        dao.setWatchLater(video.id, !video.isWatchLater)
    }

    suspend fun toggleHidden(video: VideoItem) {
        dao.setHidden(video.id, !video.isHidden)
    }

    suspend fun updateOfflineState(id: Long, offlinePath: String?, offlineStatus: String) {
        dao.updateOfflineState(id, offlinePath, offlineStatus)
    }
}
