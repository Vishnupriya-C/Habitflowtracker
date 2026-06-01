package com.example.data

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object StreakCalculator {
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    fun calculateStreak(logs: List<HabitLog>, todayStr: String): Pair<Int, Int> {
        val completedDatesString = logs.filter { it.completed }.map { it.dateString }.distinct().sortedDescending()
        if (completedDatesString.isEmpty()) return Pair(0, 0)

        val completedDatesList = mutableListOf<Date>()
        for (dateStr in completedDatesString) {
            try {
                dateFormat.parse(dateStr)?.let { completedDatesList.add(it) }
            } catch (e: Exception) {
                // ignore
            }
        }

        if (completedDatesList.isEmpty()) return Pair(0, 0)

        // Find best historical streak
        var bestStreak = 0
        var tempSec = 0
        var prevDate: Date? = null
        val calendar = Calendar.getInstance()

        // Sort ascending to find historical streaks
        val sortedDates = completedDatesList.sorted()
        for (date in sortedDates) {
            if (prevDate == null) {
                tempSec = 1
            } else {
                calendar.time = prevDate
                calendar.add(Calendar.DAY_OF_YEAR, 1)
                val expectedNext = calendar.time
                
                val expectedStr = dateFormat.format(expectedNext)
                val dateStr = dateFormat.format(date)
                
                if (expectedStr == dateStr) {
                    tempSec++
                } else if (dateFormat.format(prevDate) == dateStr) {
                    // Same day duplicate logs, ignore
                } else {
                    if (tempSec > bestStreak) {
                        bestStreak = tempSec
                    }
                    tempSec = 1
                }
            }
            prevDate = date
        }
        if (tempSec > bestStreak) {
            bestStreak = tempSec
        }

        // Active streak calculation from today or yesterday
        calendar.time = dateFormat.parse(todayStr) ?: Date()
        val todayFormatted = todayStr
        calendar.add(Calendar.DAY_OF_YEAR, -1)
        val yesterdayFormatted = dateFormat.format(calendar.time)

        val hasToday = completedDatesString.contains(todayFormatted)
        val hasYesterday = completedDatesString.contains(yesterdayFormatted)

        var currentStreak = 0
        if (hasToday || hasYesterday) {
            var checkDate = if (hasToday) {
                dateFormat.parse(todayStr) ?: Date()
            } else {
                dateFormat.parse(yesterdayFormatted) ?: Date()
            }
            var streakCount = 0
            val checkCalendar = Calendar.getInstance()
            
            while (true) {
                val formatted = dateFormat.format(checkDate)
                if (completedDatesString.contains(formatted)) {
                    streakCount++
                    checkCalendar.time = checkDate
                    checkCalendar.add(Calendar.DAY_OF_YEAR, -1)
                    checkDate = checkCalendar.time
                } else {
                    break
                }
            }
            currentStreak = streakCount
        }

        if (currentStreak > bestStreak) {
            bestStreak = currentStreak
        }

        return Pair(currentStreak, bestStreak)
    }
}
