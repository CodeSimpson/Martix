package com.cubematrix.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.cubematrix.data.local.dao.CubeDao
import com.cubematrix.data.local.dao.ProjectDao
import com.cubematrix.data.local.entity.CubeEntity
import com.cubematrix.data.local.entity.ProjectEntity

@Database(
    entities = [ProjectEntity::class, CubeEntity::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun projectDao(): ProjectDao
    abstract fun cubeDao(): CubeDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "cubematrix.db"
                ).build().also { INSTANCE = it }
            }
    }
}
