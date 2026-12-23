package com.mymanager.app

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "tasks")
data class Task(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val category: String,
    val priority: String,
    val deadlineMillis: Long?,
    val status: String = "To Do",
    val notes: String = ""
)
