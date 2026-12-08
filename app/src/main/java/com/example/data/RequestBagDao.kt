package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface RequestBagDao {
  @Query("SELECT * FROM request_bag_items ORDER BY addedAt DESC")
  fun observeBag(): Flow<List<RequestBagItemEntity>>

  @Query("SELECT * FROM request_bag_items WHERE offeringId = :offeringId LIMIT 1")
  suspend fun getById(offeringId: String): RequestBagItemEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsert(item: RequestBagItemEntity)

  @Query("DELETE FROM request_bag_items WHERE offeringId = :offeringId")
  suspend fun deleteById(offeringId: String)

  @Query("DELETE FROM request_bag_items")
  suspend fun clearAll()
}
