package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "request_bag_items")
data class RequestBagItemEntity(
  @PrimaryKey val offeringId: String,
  val title: String,
  val categoryTitle: String,
  val rateLabel: String,
  val quantity: Int = 1,
  val addedAt: Long = System.currentTimeMillis(),
)
