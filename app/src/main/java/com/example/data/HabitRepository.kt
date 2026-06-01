package com.example.data

import kotlinx.coroutines.flow.Flow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class HabitRepository(private val habitDao: HabitDao) {

    val allHabits: Flow<List<Habit>> = habitDao.getAllHabitsFlow()
    val allLogs: Flow<List<HabitLog>> = habitDao.getAllLogsFlow()

    suspend fun insertHabit(habit: Habit): Long {
        return habitDao.insertHabit(habit)
    }

    suspend fun updateHabit(habit: Habit) {
        habitDao.updateHabit(habit)
    }

    suspend fun archiveHabit(id: Long) {
        habitDao.archiveHabit(id)
    }

    suspend fun deleteHabit(id: Long) {
        habitDao.deleteHabit(id)
        habitDao.deleteLogsForHabit(id)
    }

    suspend fun toggleHabitCompletion(habitId: Long, dateStr: String, completed: Boolean) {
        if (completed) {
            val existing = habitDao.getLogForDateAndHabit(dateStr, habitId)
            if (existing == null) {
                habitDao.insertLog(HabitLog(habitId = habitId, dateString = dateStr))
            }
        } else {
            habitDao.deleteLogForDateAndHabit(dateStr, habitId)
        }

        // Always recalculate streak for this habit
        val habit = habitDao.getHabitById(habitId)
        if (habit != null) {
            val logs = habitDao.getLogsForHabit(habitId)
            val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
            val (currentStreak, bestStreak) = StreakCalculator.calculateStreak(logs, todayStr)
            
            val updated = habit.copy(
                streak = currentStreak,
                bestStreak = bestStreak,
                lastCompletedDate = if (completed) dateStr else habit.lastCompletedDate
            )
            habitDao.updateHabit(updated)
        }
    }

    suspend fun getAllRawHabits(): List<Habit> {
        return habitDao.getAllHabits()
    }

    suspend fun getLogsForHabit(habitId: Long): List<HabitLog> {
        return habitDao.getLogsForHabit(habitId)
    }

    suspend fun backupDataJson(): String {
        val habits = habitDao.getAllHabits()
        val allLogsList = mutableListOf<HabitLog>()
        for (habit in habits) {
            allLogsList.addAll(habitDao.getLogsForHabit(habit.id))
        }
        val backup = BackupData(habits, allLogsList)
        return BackupData.toJson(backup)
    }

    suspend fun restoreDataJson(json: String): Boolean {
        return try {
            val backup = BackupData.fromJson(json)
            if (backup != null) {
                habitDao.clearAllHabits()
                habitDao.clearAllLogs()
                habitDao.insertAllHabits(backup.habits)
                habitDao.insertAllLogs(backup.logs)
                true
            } else {
                false
            }
        } catch (e: Exception) {
            false
        }
    }

    suspend fun loadInitialSampleData() {
        // Only load if table is completely empty
        val habits = habitDao.getAllHabits()
        if (habits.isEmpty()) {
            val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
            
            // Generate some daily habits
            val sampleHabits = listOf(
                Habit(
                    id = 1L,
                    name = "Drink Water",
                    description = "Stay hydrated: 8 glasses of water daily.",
                    category = "Health",
                    iconName = "Water Drop",
                    frequency = "Daily",
                    reminderHour = 8,
                    reminderMinute = 0
                ),
                Habit(
                    id = 2L,
                    name = "Daily Reading",
                    description = "Read 10 pages of a book to expand knowledge.",
                    category = "Learning",
                    iconName = "Book",
                    frequency = "Daily",
                    reminderHour = 21,
                    reminderMinute = 0
                ),
                Habit(
                    id = 3L,
                    name = "Morning Stretch",
                    description = "15 minutes of dynamic yoga stretching.",
                    category = "Fitness",
                    iconName = "Sports",
                    frequency = "Daily",
                    reminderHour = 7,
                    reminderMinute = 15
                ),
                Habit(
                    id = 4L,
                    name = "Gratitude Journal",
                    description = "Write down 3 things you are grateful for today.",
                    category = "Mindfulness",
                    iconName = "Spa",
                    frequency = "Daily",
                    reminderHour = 22,
                    reminderMinute = 30
                )
            )

            habitDao.insertAllHabits(sampleHabits)

            // Let's create some logs to give the user a nice initial streak of 3 days
            val cal = java.util.Calendar.getInstance()
            val format = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            
            val logs = mutableListOf<HabitLog>()
            
            // Drink Water completed for past 3 days (including today)
            for (i in 0..2) {
                cal.time = Date()
                cal.add(java.util.Calendar.DAY_OF_YEAR, -i)
                val dateStr = format.format(cal.time)
                logs.add(HabitLog(habitId = 1L, dateString = dateStr))
            }
            
            // Daily reading completed for past 2 days
            for (i in 1..2) {
                cal.time = Date()
                cal.add(java.util.Calendar.DAY_OF_YEAR, -i)
                val dateStr = format.format(cal.time)
                logs.add(HabitLog(habitId = 2L, dateString = dateStr))
            }

            habitDao.insertAllLogs(logs)

            // Calculate initial streaks
            for (habit in sampleHabits) {
                val hLogs = logs.filter { it.habitId == habit.id }
                val (cStreak, bStreak) = StreakCalculator.calculateStreak(hLogs, today)
                habitDao.updateHabit(habit.copy(
                    streak = cStreak,
                    bestStreak = bStreak,
                    lastCompletedDate = if (hLogs.isNotEmpty()) hLogs.first().dateString else null
                ))
            }
        }
    }
}
