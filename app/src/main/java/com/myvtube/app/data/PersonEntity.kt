package com.myvtube.app.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "people")
data class PersonEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val avatarPath: String? = null,
    val faceSignature: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "video_person_cross_ref",
    primaryKeys = ["videoId", "personId"],
    indices = [Index("personId")]
)
data class VideoPersonCrossRef(
    val videoId: Long,
    val personId: Long
)
