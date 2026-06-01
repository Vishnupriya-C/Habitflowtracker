package com.example.ui

import androidx.compose.animation.*
import androidx.compose.animation.core.spring
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.Habit
import com.example.data.HabitLog
import java.util.Locale
import java.util.Calendar
import java.util.Date
import java.text.SimpleDateFormat

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HabitApp(
    viewModel: HabitViewModel,
    modifier: Modifier = Modifier
) {
    val habits by viewModel.habits.collectAsStateWithLifecycle()
    val logs by viewModel.logs.collectAsStateWithLifecycle()
    val selectedDate by viewModel.selectedDate.collectAsStateWithLifecycle()
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val geminiReport by viewModel.geminiReport.collectAsStateWithLifecycle()
    val isGeneratingReport by viewModel.isGeneratingReport.collectAsStateWithLifecycle()
    val syncLog by viewModel.syncLog.collectAsStateWithLifecycle()
    val isSyncing by viewModel.isSyncing.collectAsStateWithLifecycle()
    val reportError by viewModel.reportGenerationError.collectAsStateWithLifecycle()

    var showAddDialog by remember { mutableStateOf(false) }
    var currentTab by remember { mutableStateOf("habits") } // "habits", "coach", "sync"

    // Calculate Completion stats for currently selected date
    val todayHabitLogs = logs.filter { it.dateString == selectedDate && it.completed }
    val totalAvailableHabits = habits.size
    val completedCount = todayHabitLogs.size
    val completionPercentage = if (totalAvailableHabits > 0) {
        completedCount.toFloat() / totalAvailableHabits.toFloat()
    } else {
        0.0f
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("app_scaffold"),
        topBar = {
            Column(
                modifier = Modifier
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                // Branding Header Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = "HabitFlow Logo",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(32.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "HabitFlow",
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.SansSerif,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    // Top Bar Actions
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        // Quick Sync Icon
                        IconButton(
                            onClick = { viewModel.runCloudSynchronization() },
                            modifier = Modifier.testTag("sync_shortcut_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.CloudSync,
                                contentDescription = "Sync Cloud",
                                tint = if (isSyncing) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        // Theme Mode Selector
                        IconButton(
                            onClick = {
                                val nextMode = when (themeMode) {
                                    "System" -> "Light"
                                    "Light" -> "Dark"
                                    else -> "System"
                                }
                                viewModel.setThemeMode(nextMode)
                            },
                            modifier = Modifier.testTag("theme_toggle")
                        ) {
                            Icon(
                                imageVector = when (themeMode) {
                                    "Light" -> Icons.Default.LightMode
                                    "Dark" -> Icons.Default.DarkMode
                                    else -> Icons.Default.SettingsBrightness
                                },
                                contentDescription = "Toggle Theme"
                            )
                        }
                    }
                }

                if (currentTab == "habits") {
                    Spacer(modifier = Modifier.height(12.dp))

                    // Interactive 7-Day Timeline Strip
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        viewModel.getWeekdayLetters().forEach { (dayLetter, dateStr) ->
                            val isSelected = dateStr == selectedDate
                            val dayCompletions = logs.filter { it.dateString == dateStr && it.completed }
                            val isFullyDone = habits.isNotEmpty() && dayCompletions.size >= habits.size

                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent
                                    )
                                    .clickable { viewModel.selectDate(dateStr) }
                                    .padding(vertical = 8.dp)
                                    .testTag("day_strip_$dateStr")
                            ) {
                                Text(
                                    text = dayLetter,
                                    fontSize = 13.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                isFullyDone -> MaterialTheme.colorScheme.primaryContainer
                                                dayCompletions.isNotEmpty() -> MaterialTheme.colorScheme.secondaryContainer
                                                else -> MaterialTheme.colorScheme.surfaceVariant
                                            }
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (dayCompletions.isNotEmpty()) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = "Done",
                                            tint = if (isFullyDone) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f))
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        bottomBar = {
            // Elegant Tab Bar Navigation Controller
            NavigationBar(
                modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars),
                tonalElevation = 8.dp
            ) {
                NavigationBarItem(
                    selected = currentTab == "habits",
                    onClick = { currentTab = "habits" },
                    icon = { Icon(Icons.Default.List, contentDescription = "Habits") },
                    label = { Text("Track") },
                    modifier = Modifier.testTag("tab_habits")
                )
                NavigationBarItem(
                    selected = currentTab == "monthly",
                    onClick = { currentTab = "monthly" },
                    icon = { Icon(Icons.Default.DateRange, contentDescription = "Monthly Grid") },
                    label = { Text("Monthly") },
                    modifier = Modifier.testTag("tab_monthly")
                )
                NavigationBarItem(
                    selected = currentTab == "coach",
                    onClick = { currentTab = "coach" },
                    icon = { Icon(Icons.Default.Psychology, contentDescription = "AI Coach") },
                    label = { Text("AI Analytics") },
                    modifier = Modifier.testTag("tab_coach")
                )
                NavigationBarItem(
                    selected = currentTab == "sync",
                    onClick = { currentTab = "sync" },
                    icon = { Icon(Icons.Default.SyncAlt, contentDescription = "Sync Logs") },
                    label = { Text("Cloud Sync") },
                    modifier = Modifier.testTag("tab_sync")
                )
            }
        },
        floatingActionButton = {
            if (currentTab == "habits") {
                FloatingActionButton(
                    onClick = { showAddDialog = true },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier
                        .testTag("add_habit_fab")
                        .padding(bottom = 16.dp)
                ) {
                    Icon(imageVector = Icons.Default.Add, contentDescription = "Add Habit")
                }
            }
        },
        floatingActionButtonPosition = FabPosition.End
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            // Overall Summary Dashboard Card
            if (currentTab == "habits") {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("summary_dashboard_card"),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                    ),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = if (selectedDate == viewModel.getCurrentDateString()) "Today's Score" else "Performance: $selectedDate",
                                    fontSize = 14.sp,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                                    fontWeight = FontWeight.SemiBold
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "$completedCount of $totalAvailableHabits Completed",
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                            
                            // Flames Streak Count
                            var aggregateStreak = 0
                            if (habits.isNotEmpty()) {
                                aggregateStreak = habits.maxOf { it.streak }
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f))
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = "🔥 $aggregateStreak Streak",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Progress indicator
                        LinearProgressIndicator(
                            progress = completionPercentage,
                            modifier = Modifier
                                            .fillMaxWidth()
                                            .height(8.dp)
                                            .clip(RoundedCornerShape(4.dp)),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                        )

                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "${(completionPercentage * 100).toInt()}% completion target reached for this day.",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f),
                            textAlign = TextAlign.End,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }

            // Tab Switching content holder
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                when (currentTab) {
                    "habits" -> {
                        HabitsTabContent(
                            habits = habits,
                            logs = logs,
                            selectedDate = selectedDate,
                            toggleHabit = { id, comp -> viewModel.toggleHabit(id, comp) },
                            deleteHabit = { id -> viewModel.deleteHabit(id) }
                        )
                    }
                    "monthly" -> {
                        MonthlyTabContent(
                            habits = habits,
                            logs = logs,
                            toggleHabitForDate = { id, dateStr, comp -> viewModel.toggleHabitForDate(id, dateStr, comp) }
                        )
                    }
                    "coach" -> {
                        CoachTabContent(
                            geminiReport = geminiReport,
                            isGenerating = isGeneratingReport,
                            error = reportError,
                            generateReport = { viewModel.generateWeeklyAnalyticsReport() }
                        )
                    }
                    "sync" -> {
                        SyncTabContent(
                            syncLogs = syncLog,
                            isSyncing = isSyncing,
                            onSyncCloud = { viewModel.runCloudSynchronization() },
                            onExport = { viewModel.exportBackupProfile() },
                            onImport = { viewModel.importBackupProfile(it) }
                        )
                    }
                }
            }
        }
    }

    // Modal dialog to add custom high-fidelity habits
    if (showAddDialog) {
        AddHabitDialog(
            onDismiss = { showAddDialog = false },
            onSave = { name, desc, category, icon, freq, hr, min ->
                viewModel.addHabit(name, desc, category, icon, freq, hr, min)
                showAddDialog = false
            }
        )
    }
}

// ---------------- HABITS TRACKING TAB ----------------
@Composable
fun HabitsTabContent(
    habits: List<Habit>,
    logs: List<HabitLog>,
    selectedDate: String,
    toggleHabit: (Long, Boolean) -> Unit,
    deleteHabit: (Long) -> Unit
) {
    if (habits.isEmpty()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp)
                .testTag("empty_habits_container"),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Default.AddTask,
                contentDescription = "New habit placeholder",
                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
                modifier = Modifier.size(72.dp)
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Welcome to HabitFlow!",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Track daily habits and build incredible streaks. Tap the '+' button below to add your first goal!",
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    } else {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("habits_list"),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(habits, key = { it.id }) { habit ->
                val isCompleted = logs.any { it.habitId == habit.id && it.dateString == selectedDate && it.completed }

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("habit_card_${habit.id}"),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isCompleted) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
                        } else {
                            MaterialTheme.colorScheme.surface
                        }
                    ),
                    border = CardDefaults.outlinedCardBorder().copy(
                        brush = Brush.linearGradient(
                            listOf(
                                if (isCompleted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                if (isCompleted) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outlineVariant
                            )
                        )
                    ),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Category Icon Badge
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    getCategoryColor(habit.category).copy(alpha = 0.15f)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = getCategoryIcon(habit.iconName),
                                contentDescription = habit.category,
                                tint = getCategoryColor(habit.category),
                                modifier = Modifier.size(24.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        // Habit Body Details
                        Column(
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = habit.name,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(getCategoryColor(habit.category).copy(alpha = 0.2f))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = habit.category,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = getCategoryColor(habit.category)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = habit.description,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                            
                            // Streak count and reminders status
                            Row(
                                modifier = Modifier.padding(top = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "🔥 ${habit.streak}d streak (Best: ${habit.bestStreak}d)",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                if (habit.reminderHour != null && habit.reminderMinute != null) {
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Icon(
                                        imageVector = Icons.Default.NotificationsActive,
                                        contentDescription = "Notification indicator",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Spacer(modifier = Modifier.width(2.dp))
                                    Text(
                                        text = String.format(Locale.US, "%02d:%02d", habit.reminderHour, habit.reminderMinute),
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        // Actions Panel
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            // Delete Button
                            IconButton(
                                onClick = { deleteHabit(habit.id) },
                                modifier = Modifier
                                    .size(36.dp)
                                    .testTag("delete_habit_${habit.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DeleteOutline,
                                    contentDescription = "Delete habit",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(4.dp))

                            // Custom accessible Checkbox (Ripple feedback, 48dp target)
                            IconButton(
                                onClick = { toggleHabit(habit.id, !isCompleted) },
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isCompleted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
                                    )
                                    .testTag("toggle_checkbox_${habit.id}")
                            ) {
                                Icon(
                                    imageVector = if (isCompleted) Icons.Default.Check else Icons.Default.RadioButtonUnchecked,
                                    contentDescription = "Check task",
                                    tint = if (isCompleted) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ---------------- AI COACH ANALYTICS TAB ----------------
@Composable
fun CoachTabContent(
    geminiReport: String?,
    isGenerating: Boolean,
    error: String?,
    generateReport: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("coach_container")
    ) {
        Text(
            text = "AI Personal Habits Coach",
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Leverage Google Gemini API to analyze weekly completions and streaks for highly personalized motivational tips.",
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(14.dp))

        Button(
            onClick = generateReport,
            enabled = !isGenerating,
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("generate_report_button")
        ) {
            if (isGenerating) {
                CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    color = MaterialTheme.colorScheme.onPrimary,
                    strokeWidth = 2.dp
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Analyzing Tracking Sheets...")
            } else {
                Icon(imageVector = Icons.Default.Psychology, contentDescription = "AI Analyze")
                Spacer(modifier = Modifier.width(8.dp))
                Text("Create Weekly AI Coaching Report")
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (error != null) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
            ) {
                Text(
                    text = "Report Compilation Error: $error",
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .testTag("report_text_card"),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
            shape = RoundedCornerShape(16.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                if (geminiReport != null) {
                    LazyColumn(modifier = Modifier.fillMaxSize()) {
                        item {
                            Text(
                                text = geminiReport,
                                fontSize = 14.sp,
                                lineHeight = 20.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else if (isGenerating) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Analyzing completion rates and streak highlights...",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Analytics,
                            contentDescription = "Placeholder",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.size(64.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "No report generated yet.",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Tap the button above to synthesize your tracked habits into a personalized feedback report.",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                }
            }
        }
    }
}

// ---------------- CLOUD SYNC & BACKUP TAB ----------------
@Composable
fun SyncTabContent(
    syncLogs: List<String>,
    isSyncing: Boolean,
    onSyncCloud: () -> Unit,
    onExport: () -> String,
    onImport: (String) -> Boolean
) {
    val clipboardManager = LocalClipboardManager.current
    var importText by remember { mutableStateOf("") }
    var successAlert by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("sync_container"),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "Cloud Sync & Backup Hub",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Back up and restore your tracked checklists to cloud servers, or export physical JSON profiles to secure your consistency metrics.",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Main Sync Action button
        item {
            Button(
                onClick = onSyncCloud,
                enabled = !isSyncing,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("sync_cloud_button")
            ) {
                if (isSyncing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Syncing States...")
                } else {
                    Icon(imageVector = Icons.Default.Sync, contentDescription = "Sync Now")
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Sync Now with Cloud Sync Server")
                }
            }
        }

        // Live status Terminal box
        item {
            Text(
                text = "Live Sync Logging Terminal",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.Black),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(10.dp),
                    reverseLayout = false
                ) {
                    items(syncLogs) { log ->
                        Text(
                            text = log,
                            color = Color.Green,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.padding(bottom = 2.dp)
                        )
                    }
                }
            }
        }

        // Manual backup export and text importer
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp)
                ) {
                    Text(
                        text = "Local Backup Key Exchange",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Generate or paste a manual backup payload to clone progress indicators across device frames.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                val json = onExport()
                                clipboardManager.setText(AnnotatedString(json))
                                successAlert = "JSON Backup copied to clipboard! Save it securely."
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                            modifier = Modifier.weight(1f).testTag("export_backup_button")
                        ) {
                            Icon(imageVector = Icons.Default.ContentCopy, contentDescription = "Copy")
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Export Backup JSON")
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = importText,
                        onValueChange = { importText = it },
                        label = { Text("Paste JSON Backup String Here") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(100.dp)
                            .testTag("import_text_input"),
                        textStyle = TextStyle(fontSize = 11.sp, fontFamily = FontFamily.Monospace),
                        shape = RoundedCornerShape(10.dp)
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Button(
                        onClick = {
                            val ok = onImport(importText)
                            if (ok) {
                                successAlert = "Database Backup restored successfully!"
                                importText = ""
                            } else {
                                successAlert = "Restoration aborted: invalid JSON content."
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary),
                        modifier = Modifier.fillMaxWidth().testTag("import_backup_button")
                    ) {
                        Icon(imageVector = Icons.Default.SettingsBackupRestore, contentDescription = "Restore")
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Restore and Overwrite Database")
                    }
                }
            }
        }

        if (successAlert != null) {
            item {
                Snackbar(
                    action = {
                        TextButton(onClick = { successAlert = null }) {
                            Text("OK", color = MaterialTheme.colorScheme.inversePrimary)
                        }
                    },
                    modifier = Modifier.padding(vertical = 8.dp)
                ) {
                    Text(successAlert!!)
                }
            }
        }
    }
}

// ---------------- ADD HABIT MODAL DIALOG ----------------
@Composable
fun AddHabitDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, Int?, Int?) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Health") }
    var iconName by remember { mutableStateOf("Water Drop") }
    val frequency by remember { mutableStateOf("Daily") }
    
    var setReminder by remember { mutableStateOf(false) }
    var hour by remember { mutableStateOf("08") }
    var minute by remember { mutableStateOf("00") }

    val categories = listOf("Health", "Mindfulness", "Work", "Fitness", "Learning", "Creative", "Life")
    val iconsMap = mapOf(
        "Water Drop" to "Water Drop",
        "Lotus/Meditation" to "Spa",
        "Briefcase" to "Work",
        "Dumbbell/Run" to "Sports",
        "Book/Read" to "Book",
        "Palette" to "Palette",
        "Checkmark" to "Check Circle"
    )

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp)
                .testTag("add_habit_dialog"),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            LazyColumn(
                modifier = Modifier
                    .padding(20.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Text(
                        text = "New habit goal",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                item {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("What habit do you want to track?") },
                        placeholder = { Text("e.g., Read 10 Pages") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("habit_name_input"),
                        shape = RoundedCornerShape(12.dp)
                    )
                }

                item {
                    OutlinedTextField(
                        value = desc,
                        onValueChange = { desc = it },
                        label = { Text("Motivation or description") },
                        placeholder = { Text("e.g., Expansion of mind") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("habit_desc_input"),
                        shape = RoundedCornerShape(12.dp)
                    )
                }

                item {
                    Text("Select Category", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(text = "Common Categories", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        categories.chunked(3).forEach { rowList ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                rowList.forEach { cat ->
                                    val isSel = category == cat
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(
                                                if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                                            )
                                            .clickable {
                                                category = cat
                                                // auto assign icon based on category for ease of use
                                                iconName = when(cat) {
                                                    "Health" -> "Water Drop"
                                                    "Mindfulness" -> "Spa"
                                                    "Fitness" -> "Sports"
                                                    "Work" -> "Work"
                                                    "Learning" -> "Book"
                                                    "Creative" -> "Palette"
                                                    else -> "Check Circle"
                                                }
                                            }
                                            .padding(vertical = 8.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = cat,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isSel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Icon selection row
                item {
                    Text("Icon Preset", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        iconsMap.forEach { (label, iconKey) ->
                            val isSel = iconName == iconKey
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                                    )
                                    .clickable { iconName = iconKey },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = getCategoryIcon(iconKey),
                                    contentDescription = label,
                                    tint = if (isSel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                // Daily Reminder Setup
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Enable Daily Reminder",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Switch(
                            checked = setReminder,
                            onCheckedChange = { setReminder = it },
                            modifier = Modifier.testTag("reminder_switch")
                        )
                    }
                }

                if (setReminder) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = hour,
                                onValueChange = { if (it.length <= 2) hour = it },
                                label = { Text("Hour (00-23)") },
                                modifier = Modifier.weight(1f).testTag("reminder_hour_input")
                            )
                            Text(":")
                            OutlinedTextField(
                                value = minute,
                                onValueChange = { if (it.length <= 2) minute = it },
                                label = { Text("Min (00-59)") },
                                modifier = Modifier.weight(1f).testTag("reminder_min_input")
                            )
                        }
                    }
                }

                // Dialog Buttons
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = onDismiss, modifier = Modifier.testTag("dismiss_add_button")) {
                            Text("Cancel")
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                if (name.isNotBlank()) {
                                    val rHour = if (setReminder) hour.toIntOrNull() else null
                                    val rMin = if (setReminder) minute.toIntOrNull() else null
                                    onSave(name, desc, category, iconName, frequency, rHour, rMin)
                                }
                            },
                            enabled = name.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            modifier = Modifier.testTag("save_habit_button")
                        ) {
                            Text("Add Goal")
                        }
                    }
                }
            }
        }
    }
}

// Helper color and icon converters
fun getCategoryIcon(iconName: String): ImageVector {
    return when (iconName) {
        "Water Drop" -> Icons.Default.Opacity
        "Spa" -> Icons.Default.Spa
        "Work" -> Icons.Default.Work
        "Sports" -> Icons.Default.FitnessCenter
        "Book" -> Icons.Default.Book
        "Palette" -> Icons.Default.Palette
        else -> Icons.Default.CheckCircle
    }
}

fun getCategoryColor(category: String): Color {
    return when (category) {
        "Health" -> Color(0xFF2196F3)
        "Mindfulness" -> Color(0xFF4CAF50)
        "Fitness" -> Color(0xFFFF9800)
        "Work" -> Color(0xFF9C27B0)
        "Learning" -> Color(0xFF607D8B)
        "Creative" -> Color(0xFFE91E63)
        else -> Color(0xFF3F51B5)
    }
}

// ---------------- MONTHLY STREAK & COMPLETION TREND CHART ----------------
@Composable
fun MonthlyProgressChart(
    habits: List<Habit>,
    currentMonthLogs: List<HabitLog>,
    daysList: List<Triple<Int, String, String>>
) {
    val activeHabitIds = habits.map { it.id }.toSet()
    
    // Calculate completions per day
    val dailyRates = daysList.map { (_, _, dateStr) ->
        val completedOnDay = currentMonthLogs.filter { 
            it.dateString == dateStr && it.completed && it.habitId in activeHabitIds 
        }.size
        if (habits.isNotEmpty()) completedOnDay.toFloat() / habits.size.toFloat() else 0f
    }
    
    val avgCompletion = if (dailyRates.isNotEmpty()) dailyRates.average() * 100 else 0.0
    val perfectDaysCount = dailyRates.count { it >= 1.0f }
    val totalLoggedCompletions = currentMonthLogs.filter { it.completed && it.habitId in activeHabitIds }.size

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp)
            .testTag("monthly_progress_chart_card"),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(1.dp)
        ),
        shape = RoundedCornerShape(16.dp),
        border = CardDefaults.outlinedCardBorder()
    ) {
        Column(
            modifier = Modifier.padding(14.dp)
        ) {
            // Header stats
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Monthly Completion Trend",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Avg: ${String.format(Locale.US, "%.1f", avgCompletion)}% • $perfectDaysCount Perfect Days",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.secondaryContainer)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "🏆 $totalLoggedCompletions Check-ins",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(14.dp))
            
            // Draw Graph Area
            val primaryColor = MaterialTheme.colorScheme.primary
            val outlineColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f)
            val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant
            
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(90.dp)
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                ) {
                    val width = size.width
                    val height = size.height
                    
                    val leftPadding = 80f
                    val rightPadding = 20f
                    val topPadding = 10f
                    val bottomPadding = 20f
                    
                    val graphWidth = width - leftPadding - rightPadding
                    val graphHeight = height - topPadding - bottomPadding
                    
                    // Draw horizontal grid lines (0%, 50%, 100%)
                    val gridPercentages = listOf(0f, 0.5f, 1f)
                    gridPercentages.forEach { pct ->
                        val y = topPadding + graphHeight * (1f - pct)
                        drawLine(
                            color = outlineColor,
                            start = Offset(leftPadding, y),
                            end = Offset(width - rightPadding, y),
                            strokeWidth = 1f
                        )
                    }
                    
                    if (dailyRates.isNotEmpty()) {
                        val pointsCount = dailyRates.size
                        val stepX = graphWidth / (pointsCount - 1).coerceAtLeast(1)
                        
                        val fillPath = Path()
                        val strokePath = Path()
                        
                        dailyRates.forEachIndexed { idx, rate ->
                            val x = leftPadding + idx * stepX
                            val y = topPadding + graphHeight * (1f - rate)
                            
                            if (idx == 0) {
                                strokePath.moveTo(x, y)
                                fillPath.moveTo(x, topPadding + graphHeight)
                                fillPath.lineTo(x, y)
                            } else {
                                strokePath.lineTo(x, y)
                                fillPath.lineTo(x, y)
                            }
                        }
                        
                        if (pointsCount > 0) {
                            val lastX = leftPadding + (pointsCount - 1) * stepX
                            fillPath.lineTo(lastX, topPadding + graphHeight)
                            fillPath.close()
                            
                            // Draw filled gradient area under curve
                            drawPath(
                                path = fillPath,
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        primaryColor.copy(alpha = 0.25f),
                                        primaryColor.copy(alpha = 0.0f)
                                    ),
                                    startY = topPadding,
                                    endY = topPadding + graphHeight
                                )
                            )
                        }
                        
                        // Draw outline stroke path
                        drawPath(
                            path = strokePath,
                            color = primaryColor,
                            style = Stroke(
                                width = 2f.toDp().toPx(),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )
                        
                        // Draw critical nodes/dots for checked-in milestones
                        dailyRates.forEachIndexed { idx, rate ->
                            if (rate > 0f) {
                                val x = leftPadding + idx * stepX
                                val y = topPadding + graphHeight * (1f - rate)
                                drawCircle(
                                    color = primaryColor,
                                    radius = 2.5f.toDp().toPx(),
                                    center = Offset(x, y)
                                )
                            }
                        }
                    }
                }
                
                // Overlay text labels on Y axis
                Column(
                    modifier = Modifier
                        .fillMaxHeight()
                        .padding(bottom = 6.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.Start
                ) {
                    Text("100%", fontSize = 7.sp, fontWeight = FontWeight.Bold, color = onSurfaceVariant)
                    Text("50%", fontSize = 7.sp, fontWeight = FontWeight.Bold, color = onSurfaceVariant)
                    Text("0%", fontSize = 7.sp, fontWeight = FontWeight.Bold, color = onSurfaceVariant)
                }
            }
            
            // X-Axis labels
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 30.dp, top = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Day 1", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = onSurfaceVariant)
                Text("Day 10", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = onSurfaceVariant)
                Text("Day 20", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = onSurfaceVariant)
                Text("Day ${daysList.size}", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = onSurfaceVariant)
            }
            
            // Category Performance breakdown line bar if active
            if (habits.isNotEmpty()) {
                val categoryCompletions = habits.groupBy { it.category }.mapValues { (cat, catHabits) ->
                    val catHabitIds = catHabits.map { it.id }.toSet()
                    currentMonthLogs.filter { it.completed && it.habitId in catHabitIds }.size
                }.filter { it.value > 0 }
                
                val grandTotalCompletions = categoryCompletions.values.sum().toFloat()
                
                if (grandTotalCompletions > 0) {
                    Spacer(modifier = Modifier.height(10.dp))
                    
                    Text(
                        text = "Distribution by Category",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                    
                    // Segmented horizontal distribution indicator bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                    ) {
                        categoryCompletions.forEach { (cat, count) ->
                            val proportion = count.toFloat() / grandTotalCompletions
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .weight(proportion.coerceAtLeast(0.01f))
                                    .background(getCategoryColor(cat))
                            )
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(6.dp))
                    
                    // Legend elements horizontal row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        categoryCompletions.forEach { (cat, count) ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(getCategoryColor(cat))
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "$cat ($count)",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ---------------- MONTHLY TABULAR TRACKING LEDGER ----------------
@Composable
fun MonthlyTabContent(
    habits: List<Habit>,
    logs: List<HabitLog>,
    toggleHabitForDate: (Long, String, Boolean) -> Unit
) {
    var currentCal by remember { mutableStateOf(Calendar.getInstance()) }
    val monthName = currentCal.getDisplayName(Calendar.MONTH, Calendar.LONG, Locale.US)
    val year = currentCal.get(Calendar.YEAR)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("monthly_tab_container")
    ) {
        // Month Picker Selector Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = {
                    val newCal = currentCal.clone() as Calendar
                    newCal.add(Calendar.MONTH, -1)
                    currentCal = newCal
                },
                modifier = Modifier.testTag("prev_month_button")
            ) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Previous Month")
            }

            Text(
                text = "$monthName $year",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.testTag("current_month_text")
            )

            IconButton(
                onClick = {
                    val newCal = currentCal.clone() as Calendar
                    newCal.add(Calendar.MONTH, 1)
                    currentCal = newCal
                },
                modifier = Modifier.testTag("next_month_button")
            ) {
                Icon(Icons.Default.ArrowForward, contentDescription = "Next Month")
            }
        }

        Text(
            text = "Interactive Ledger: scroll horizontally to view days. Tap any cell to log completions.",
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 12.dp)
        )

        if (habits.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No trackable habits configured. Build progress cards from the Track tab first!",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            val maxDays = currentCal.getActualMaximum(Calendar.DAY_OF_MONTH)
            val sdfDayLetter = SimpleDateFormat("EEEEE", Locale.US) // absolute single letter day name representation
            val daysList = (1..maxDays).map { dayNum ->
                val tempCal = currentCal.clone() as Calendar
                tempCal.set(Calendar.DAY_OF_MONTH, dayNum)
                val dateStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(tempCal.time)
                val dayLetter = sdfDayLetter.format(tempCal.time)
                Triple(dayNum, dayLetter, dateStr)
            }

            val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
            val verticalScrollStateShared = rememberScrollState() // synchronizes exactly 1:1 with left sticky column!

            // Add the dynamic trend visualization chart
            MonthlyProgressChart(
                habits = habits,
                currentMonthLogs = logs,
                daysList = daysList
            )

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = CardDefaults.outlinedCardBorder(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxSize()
                ) {
                    // 1. LEFT PINNED STICKY NAMES
                    Column(
                        modifier = Modifier.width(130.dp)
                    ) {
                        // Title header
                        Box(
                            modifier = Modifier
                                .height(56.dp)
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                                .padding(horizontal = 12.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Text(
                                text = "Habit Name",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(MaterialTheme.colorScheme.outlineVariant)
                        )

                        // Habit names vertical scroll
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .verticalScroll(verticalScrollStateShared)
                        ) {
                            habits.forEachIndexed { idx, habit ->
                                val isEven = idx % 2 == 0
                                Box(
                                    modifier = Modifier
                                        .height(56.dp)
                                        .fillMaxWidth()
                                        .background(
                                            if (isEven) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.15f)
                                        )
                                        .padding(horizontal = 12.dp, vertical = 4.dp),
                                    contentAlignment = Alignment.CenterStart
                                ) {
                                    Column {
                                        Text(
                                            text = habit.name,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = habit.category,
                                            fontSize = 9.sp,
                                            color = getCategoryColor(habit.category),
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }

                                if (idx < habits.lastIndex) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(1.dp)
                                            .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                    )
                                }
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .width(1.dp)
                            .background(MaterialTheme.colorScheme.outlineVariant)
                    )

                    // 2. RIGHT SCROLLABLE DAYS OF THE MONTH
                    val horizontalScrollState = rememberScrollState()

                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(horizontalScrollState)
                    ) {
                        daysList.forEach { (dayNum, dayLetter, dateStr) ->
                            val isToday = dateStr == todayStr

                            Column(
                                modifier = Modifier.width(52.dp)
                            ) {
                                // Day column header
                                Box(
                                    modifier = Modifier
                                        .height(56.dp)
                                        .fillMaxWidth()
                                        .background(
                                            if (isToday) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = dayLetter,
                                            fontSize = 10.sp,
                                            color = if (isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = dayNum.toString(),
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = if (isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(1.dp)
                                        .background(MaterialTheme.colorScheme.outlineVariant)
                                )

                                // Vertical columns alignment using verticalScrollStateShared!
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .verticalScroll(verticalScrollStateShared)
                                ) {
                                    habits.forEachIndexed { idx, habit ->
                                        val isCompleted = logs.any { it.habitId == habit.id && it.dateString == dateStr && it.completed }
                                        val isEven = idx % 2 == 0

                                        Box(
                                            modifier = Modifier
                                                .height(56.dp)
                                                .fillMaxWidth()
                                                .background(
                                                    if (isEven) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.15f)
                                                )
                                                .clickable {
                                                    toggleHabitForDate(habit.id, dateStr, !isCompleted)
                                                }
                                                .testTag("cell_${habit.id}_$dateStr"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(28.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        if (isCompleted) getCategoryColor(habit.category)
                                                        else getCategoryColor(habit.category).copy(alpha = 0.08f)
                                                    ),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (isCompleted) {
                                                    Icon(
                                                        imageVector = Icons.Default.Check,
                                                        contentDescription = "Completed",
                                                        tint = Color.White,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                } else {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(6.dp)
                                                            .clip(CircleShape)
                                                            .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.2f))
                                                    )
                                                }
                                            }
                                        }

                                        if (idx < habits.lastIndex) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(1.dp)
                                                    .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                            )
                                        }
                                    }
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .width(1.dp)
                                    .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                            )
                        }
                    }
                }
            }
        }
    }
}
