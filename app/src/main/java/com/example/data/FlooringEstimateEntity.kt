package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "flooring_estimates")
data class FlooringEstimateEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val roomName: String,
  val cityName: String,
  val materialName: String,
  val lengthMeters: Double,
  val widthMeters: Double,
  val wastePercent: Int,
  val includePrepAndTrim: Boolean,
  val netAreaSqm: Double,
  val totalAreaSqm: Double,
  val estimatedBoxes: Int,
  val minTotalSar: Int,
  val maxTotalSar: Int,
  val createdAt: Long = System.currentTimeMillis(),
)
