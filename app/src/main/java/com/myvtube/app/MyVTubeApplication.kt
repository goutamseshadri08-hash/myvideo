package com.myvtube.app

import android.app.Application
import com.myvtube.app.data.AppDatabase
import com.myvtube.app.data.VideoRepository

class MyVTubeApplication : Application() {
    val database: AppDatabase by lazy { AppDatabase.getInstance(this) }
    val repository: VideoRepository by lazy { VideoRepository(database.videoDao()) }
}
