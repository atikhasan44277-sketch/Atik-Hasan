package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface FlooringEstimateDao {
  @Query("SELECT * FROM flooring_estimates ORDER BY createdAt DESC")
  fun observeAll(): Flow<List<FlooringEstimateEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(entity: FlooringEstimateEntity): Long

  @Query("DELETE FROM flooring_estimates WHERE id = :id")
  suspend fun deleteById(id: Long)
}
