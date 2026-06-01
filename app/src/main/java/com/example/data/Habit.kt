package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
@Entity(tableName = "habits")
data class Habit(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val description: String,
    val category: String, // Health, Mindfulness, Work, Fitness, Learning, Creative, Life
    val iconName: String, // Water Drop, Spa, Work, Sports, Book, Palette, Check Circle
    val frequency: String = "Daily", // Daily, Weekly
    val streak: Int = 0,
    val bestStreak: Int = 0,
    val lastCompletedDate: String? = null, // "YYYY-MM-DD"
    val reminderHour: Int? = null,
    val reminderMinute: Int? = null,
    val isArchived: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@JsonClass(generateAdapter = true)
@Entity(tableName = "habit_logs")
data class HabitLog(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val habitId: Long,
    val dateString: String, // "YYYY-MM-DD"
    val completed: Boolean = true,
    val timestamp: Long = System.currentTimeMillis()
)
