package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "rpp_table")
data class RppEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val dateCreated: Long = System.currentTimeMillis(),
    val rppJson: String
)
