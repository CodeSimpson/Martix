package com.cubematrix.data.repository

import com.cubematrix.data.local.dao.CubeDao
import com.cubematrix.data.local.dao.ProjectDao
import com.cubematrix.data.local.entity.CubeEntity
import com.cubematrix.data.local.entity.ProjectEntity
import kotlinx.coroutines.flow.Flow
import java.util.UUID

class ProjectRepository(
    private val projectDao: ProjectDao,
    private val cubeDao: CubeDao
) {
    fun observeProjects(): Flow<List<ProjectEntity>> = projectDao.observeAll()

    suspend fun getProject(id: String): ProjectEntity? = projectDao.getById(id)

    suspend fun createProject(name: String): ProjectEntity {
        val now = System.currentTimeMillis()
        val project = ProjectEntity(
            id = UUID.randomUUID().toString(),
            name = name.ifBlank { "未命名项目" },
            createdAt = now,
            updatedAt = now
        )
        projectDao.upsert(project)
        return project
    }

    suspend fun renameProject(id: String, name: String) {
        projectDao.getById(id)?.let {
            projectDao.upsert(it.copy(name = name, updatedAt = System.currentTimeMillis()))
        }
    }

    suspend fun deleteProject(project: ProjectEntity) = projectDao.delete(project)

    fun observeCubes(projectId: String): Flow<List<CubeEntity>> = cubeDao.observeByProject(projectId)

    suspend fun getCubes(projectId: String): List<CubeEntity> = cubeDao.getByProject(projectId)

    suspend fun upsertCube(projectId: String, x: Int, y: Int, z: Int, color: Int) {
        cubeDao.upsert(CubeEntity(projectId = projectId, x = x, y = y, z = z, color = color))
    }

    suspend fun deleteCubeAt(projectId: String, x: Int, y: Int, z: Int) =
        cubeDao.deleteAt(projectId, x, y, z)

    suspend fun clearProject(projectId: String) = cubeDao.clearProject(projectId)
}
