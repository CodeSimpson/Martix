package com.cubematrix.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.cubematrix.data.local.entity.CubeEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CubeDao {
    @Query("SELECT * FROM cubes WHERE projectId = :projectId")
    fun observeByProject(projectId: String): Flow<List<CubeEntity>>

    @Query("SELECT * FROM cubes WHERE projectId = :projectId")
    suspend fun getByProject(projectId: String): List<CubeEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(cube: CubeEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(cubes: List<CubeEntity>)

    @Query("DELETE FROM cubes WHERE projectId = :projectId AND x = :x AND y = :y AND z = :z")
    suspend fun deleteAt(projectId: String, x: Int, y: Int, z: Int)

    @Query("DELETE FROM cubes WHERE projectId = :projectId")
    suspend fun clearProject(projectId: String)
}
