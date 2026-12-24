package com.myvtube.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "videos")
data class VideoItem(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val originalUrl: String,
    val streamUrl: String,
    val thumbnailUrl: String? = null,
    val sourceDomain: String,
    val mediaType: String = "VIDEO",
    val isWebEmbed: Boolean = false,
    val durationMs: Long = 0L,
    val lastPositionMs: Long = 0L,
    val isFavorite: Boolean = false,
    val isWatchLater: Boolean = false,
    val isHidden: Boolean = false,
    val offlinePath: String? = null,
    val offlineStatus: String = "NONE",
    val addedAt: Long = System.currentTimeMillis(),
    val lastWatchedAt: Long = 0L
)
