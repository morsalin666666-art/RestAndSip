package com.restandsip.app.data.local.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.restandsip.app.domain.model.WaterIntakeEntry

@Entity(
    tableName = "water_intake_entries",
    indices = [Index(value = ["dateKey"])]
)
data class WaterIntakeEntryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val dateKey: String,
    val amountMl: Int,
    val timestampEpochMs: Long
)

fun WaterIntakeEntryEntity.toDomain(): WaterIntakeEntry = WaterIntakeEntry(
    id = id,
    dateKey = dateKey,
    amountMl = amountMl,
    timestampEpochMs = timestampEpochMs
)
