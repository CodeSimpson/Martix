package com.cubematrix.di

import android.content.Context
import com.cubematrix.data.local.AppDatabase
import com.cubematrix.data.repository.ProjectRepository

/**
 * 轻量级手动依赖容器。Hilt 可在后续阶段按需引入。
 */
object ServiceLocator {
    private lateinit var database: AppDatabase

    val repository: ProjectRepository by lazy {
        ProjectRepository(database.projectDao(), database.cubeDao())
    }

    fun init(context: Context) {
        database = AppDatabase.getInstance(context)
    }
}
