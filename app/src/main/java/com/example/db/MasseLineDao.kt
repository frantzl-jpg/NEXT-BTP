package com.example.db

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface MasseLineDao {
    @Query("SELECT * FROM masse_lines WHERE projectId = :projectId ORDER BY createdAt ASC")
    fun getLinesForProject(projectId: String): Flow<List<MasseLine>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLine(line: MasseLine)

    @Update
    suspend fun updateLine(line: MasseLine)

    @Query("DELETE FROM masse_lines WHERE id = :id")
    suspend fun deleteLineById(id: String)

    @Query("DELETE FROM masse_lines WHERE projectId = :projectId AND discipline = :discipline AND subDiscipline = :subDiscipline")
    suspend fun deleteLinesForSubDiscipline(projectId: String, discipline: String, subDiscipline: String)

    @Query("DELETE FROM masse_lines WHERE projectId = :projectId")
    suspend fun clearAllLinesForProject(projectId: String)
}
