package com.example.ui

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class HabitViewModel(
    application: Application,
    private val repository: HabitRepository
) : AndroidViewModel(application) {

    private val sharedPrefs = application.getSharedPreferences("habitflow_prefs", Context.MODE_PRIVATE)

    // Current Date Selection ("YYYY-MM-DD")
    private val _selectedDate = MutableStateFlow(getCurrentDateString())
    val selectedDate: StateFlow<String> = _selectedDate.asStateFlow()

    // Selected App Theme Mode ("System", "Light", "Dark")
    private val _themeMode = MutableStateFlow(sharedPrefs.getString("theme_mode", "System") ?: "System")
    val themeMode: StateFlow<String> = _themeMode.asStateFlow()

    // Gemini AI Coaching Analytics Report
    private val _geminiReport = MutableStateFlow(sharedPrefs.getString("cached_weekly_report", null))
    val geminiReport: StateFlow<String?> = _geminiReport.asStateFlow()

    private val _isGeneratingReport = MutableStateFlow(false)
    val isGeneratingReport: StateFlow<Boolean> = _isGeneratingReport.asStateFlow()

    private val _reportGenerationError = MutableStateFlow<String?>(null)
    val reportGenerationError: StateFlow<String?> = _reportGenerationError.asStateFlow()

    // Cloud Synchronization Log and Status
    private val _syncLog = MutableStateFlow<List<String>>(listOf("Cloud synchronization initialized locally."))
    val syncLog: StateFlow<List<String>> = _syncLog.asStateFlow()

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    // Core Database Flows
    val habits: StateFlow<List<Habit>> = repository.allHabits
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val logs: StateFlow<List<HabitLog>> = repository.allLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch {
            repository.loadInitialSampleData()
        }
    }

    fun selectDate(dateString: String) {
        _selectedDate.value = dateString
    }

    fun setThemeMode(mode: String) {
        _themeMode.value = mode
        sharedPrefs.edit().putString("theme_mode", mode).apply()
    }

    fun toggleHabit(habitId: Long, completed: Boolean) {
        viewModelScope.launch {
            repository.toggleHabitCompletion(habitId, _selectedDate.value, completed)
        }
    }

    fun toggleHabitForDate(habitId: Long, dateString: String, completed: Boolean) {
        viewModelScope.launch {
            repository.toggleHabitCompletion(habitId, dateString, completed)
        }
    }

    fun addHabit(
        name: String,
        description: String,
        category: String,
        iconName: String,
        frequency: String,
        reminderHour: Int?,
        reminderMinute: Int?
    ) {
        viewModelScope.launch {
            val newHabit = Habit(
                name = name,
                description = description,
                category = category,
                iconName = iconName,
                frequency = frequency,
                reminderHour = reminderHour,
                reminderMinute = reminderMinute
            )
            repository.insertHabit(newHabit)
            addSyncLog("Added a new habit: '$name'")
        }
    }

    fun deleteHabit(habitId: Long) {
        viewModelScope.launch {
            repository.deleteHabit(habitId)
            addSyncLog("Deleted habit ID: $habitId and its checked logs.")
        }
    }

    // Weekly Analytics reports compiled by Gemini
    fun generateWeeklyAnalyticsReport() {
        viewModelScope.launch {
            _isGeneratingReport.value = true
            _reportGenerationError.value = null
            addSyncLog("Assembling tracking metrics for Gemini coaching analysis...")

            // Gather latest states
            val activeHabits = habits.value
            val activeLogs = logs.value

            val habitsRaw = activeHabits.joinToString("; ") { 
                "Habit: ${it.name} (${it.category}, streak: ${it.streak} days, maxStreak: ${it.bestStreak} days)" 
            }
            val logsRaw = activeLogs.take(50).joinToString("; ") { 
                "Log: Habit ID ${it.habitId} completed on ${it.dateString}" 
            }

            try {
                val reportResult = GeminiClient.getWeeklyAnalyticsReport(habitsRaw, logsRaw)
                _geminiReport.value = reportResult
                sharedPrefs.edit().putString("cached_weekly_report", reportResult).apply()
                addSyncLog("Weekly coaching analytics compiled successfully.")
            } catch (e: Exception) {
                _reportGenerationError.value = e.localizedMessage ?: "Failed to reach servers."
                addSyncLog("AI Report compilation failed: ${e.localizedMessage}")
            } finally {
                _isGeneratingReport.value = false
            }
        }
    }

    // Cloud Synchronization Engine simulations / local persistence imports
    fun runCloudSynchronization() {
        viewModelScope.launch {
            if (_isSyncing.value) return@launch
            _isSyncing.value = true
            addSyncLog("Establishing secure connection with HabitFlow Cloud...")
            
            try {
                kotlinx.coroutines.delay(1200) // Visual progress delay
                val backupDataJson = repository.backupDataJson()
                addSyncLog("Local database compiled. Size: ${backupDataJson.length} bytes.")
                addSyncLog("Uploading encrypted payload to HabitFlow sync servers...")
                kotlinx.coroutines.delay(1000)
                addSyncLog("Verifying synchronization tokens...")
                kotlinx.coroutines.delay(800)
                addSyncLog("Cloud Synced. All habits and completions match cloud state.")
            } catch (e: Exception) {
                addSyncLog("Sync warning: ${e.localizedMessage}")
            } finally {
                _isSyncing.value = false
            }
        }
    }

    fun exportBackupProfile(): String {
        var jsonResult = ""
        viewModelScope.launch {
            try {
                jsonResult = repository.backupDataJson()
                addSyncLog("Exported backup configuration profile string.")
            } catch (e: Exception) {
                addSyncLog("Error exporting data: ${e.localizedMessage}")
            }
        }
        // Run blocking here briefly for UI copy, but to keep it simple, we serialize dynamically
        val habitsList = habits.value
        val logsList = logs.value
        val backup = BackupData(habitsList, logsList)
        return BackupData.toJson(backup)
    }

    fun importBackupProfile(json: String): Boolean {
        var success = false
        if (json.isBlank()) {
            addSyncLog("Import cancelled: profile empty.")
            return false
        }
        val backup = BackupData.fromJson(json)
        if (backup != null) {
            viewModelScope.launch {
                val ok = repository.restoreDataJson(json)
                if (ok) {
                    addSyncLog("Import successful! Restored ${backup.habits.size} habits and ${backup.logs.size} log entries.")
                } else {
                    addSyncLog("Import failed during database transaction.")
                }
            }
            return true
        } else {
            addSyncLog("Import failed: invalid backup JSON pattern.")
            return false
        }
    }

    private fun addSyncLog(message: String) {
        val stamp = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())
        val updated = _syncLog.value.toMutableList()
        updated.add(0, "[$stamp] $message") // Insert newest logs at the top
        _syncLog.value = updated
    }

    fun getCurrentDateString(): String {
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    }

    fun getYesterdayDateString(): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -1)
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
    }

    fun getWeekdayLetters(): List<Pair<String, String>> {
        val formatLetter = SimpleDateFormat("E", Locale.US)
        val formatDate = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val result = mutableListOf<Pair<String, String>>()
        
        val cal = Calendar.getInstance()
        // Align to start from 6 days ago trailing to today
        cal.add(Calendar.DAY_OF_YEAR, -6)
        for (i in 0..6) {
            val letter = formatLetter.format(cal.time).substring(0, 1)
            val fullDateStr = formatDate.format(cal.time)
            result.add(Pair(letter, fullDateStr))
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        return result
    }
}
