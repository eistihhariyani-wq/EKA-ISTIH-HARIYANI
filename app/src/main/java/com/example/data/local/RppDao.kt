package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface RppDao {
    @Query("SELECT * FROM rpp_table ORDER BY dateCreated DESC")
    fun getAllRpps(): Flow<List<RppEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRpp(rpp: RppEntity): Long

    @Query("SELECT * FROM rpp_table WHERE id = :id")
    suspend fun getRppById(id: Int): RppEntity?

    @Query("DELETE FROM rpp_table WHERE id = :id")
    suspend fun deleteRppById(id: Int)
}
