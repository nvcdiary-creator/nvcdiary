package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.NepaliUtils
import com.example.core.NvcOrg
import com.example.core.TaskDefinition
import com.example.core.TaskModalType
import com.example.data.WorkEntry
import com.example.ui.components.DarkerCard
import com.example.ui.components.PeriodPillBar
import com.example.ui.components.TaskIconBadge
import com.example.ui.components.accentCardSurface
import com.example.ui.components.accentForeground
import com.example.ui.theme.NvcTheme

@Composable
fun DailyWorkScreen(
  isInquiryOpen: Boolean,
  workEntries: List<WorkEntry>,
  selectedDateIso: String = NepaliUtils.todayIso(),
  onSelectDateIso: (String) -> Unit = {},
  onOpenInquiry: (Boolean) -> Unit,
  onSelectTask: (TaskDefinition) -> Unit,
  onDeleteEntry: (WorkEntry) -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler(enabled = isInquiryOpen) {
    onOpenInquiry(false)
  }

  val todayMap = remember(workEntries, selectedDateIso) {
    workEntries.filter { it.day == selectedDateIso }.associateBy { it.taskKey }
  }
  val inquiryTodaySummary = remember(todayMap) {
    val keys = NvcOrg.INQUIRY_TASKS.map { it.key }.toSet()
    val entries = todayMap.filterKeys { it in keys }.values
    entries.sumOf { it.count } to entries.sumOf { it.totalMinutes }
  }

  AnimatedContent(
    targetState = isInquiryOpen,
    label = "inquiry_transition",
    modifier = modifier.fillMaxSize(),
  ) { showingInquiry ->
    if (showingInquiry) {
      InquirySubScreen(
        todayMap = todayMap,
        onBack = { onOpenInquiry(false) },
        onSelectTask = onSelectTask,
      )
    } else {
      MainDailyGridScreen(
        todayIso = selectedDateIso,
        todayMap = todayMap,
        inquiryTodaySummary = inquiryTodaySummary,
        workEntries = workEntries,
        onSelectDateIso = onSelectDateIso,
        onOpenInquiry = { onOpenInquiry(true) },
        onSelectTask = onSelectTask,
        onDeleteEntry = onDeleteEntry,
      )
    }
  }
}

@Composable
private fun MainDailyGridScreen(
  todayIso: String,
  todayMap: Map<String, WorkEntry>,
  inquiryTodaySummary: Pair<Long, Long>,
  workEntries: List<WorkEntry>,
  onSelectDateIso: (String) -> Unit,
  onOpenInquiry: () -> Unit,
  onSelectTask: (TaskDefinition) -> Unit,
  onDeleteEntry: (WorkEntry) -> Unit,
) {
  val nowMs = remember { NepaliUtils.todayMs() }
  val dateChoices = remember(nowMs) {
    listOf(
      "आज" to NepaliUtils.utcMsToIso(nowMs),
      "हिजो" to NepaliUtils.utcMsToIso(nowMs - NepaliUtils.DAY_MS),
      "अस्ति" to NepaliUtils.utcMsToIso(nowMs - 2 * NepaliUtils.DAY_MS),
    )
  }
  val selectedChoice = dateChoices.firstOrNull { it.second == todayIso } ?: dateChoices.first()
  var searchQuery by remember { mutableStateOf("") }
  val filteredTasks = remember(searchQuery) {
    val q = searchQuery.trim()
    if (q.isEmpty()) NvcOrg.DAILY_TASKS
    else NvcOrg.DAILY_TASKS.filter { it.name.contains(q, ignoreCase = true) || it.subtitle.contains(q, ignoreCase = true) }
  }
  val todayEntries = remember(workEntries, todayIso) {
    workEntries.filter { it.day == todayIso }
  }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
      .padding(horizontal = 16.dp, vertical = 12.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Column(modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth()) {
      // Quick Date Selector (One-Minute Diary Entry)
      PeriodPillBar(
        items = dateChoices,
        selected = selectedChoice,
        label = { it.first },
        onSelect = { onSelectDateIso(it.second) },
        testTagPrefix = "diary_date",
      )
      Spacer(modifier = Modifier.height(10.dp))

      // Today overview strip
      val totalTodayCount = todayEntries.sumOf { it.count }
      val totalTodayMinutes = todayEntries.sumOf { it.totalMinutes }
      DarkerCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = NvcTheme.colors.tintIndigo,
        borderColor = NvcTheme.colors.accentIndigo.copy(alpha = 0.35f),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "आजको कार्य सारांश",
              style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
              color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
              text = NepaliUtils.toBS(NepaliUtils.isoToUtcMs(todayIso)) + " • " +
                NepaliUtils.weekdayFull(NepaliUtils.isoToUtcMs(todayIso)),
              style = MaterialTheme.typography.bodySmall,
              color = NvcTheme.colors.textSecondary,
            )
          }
          Column(horizontalAlignment = Alignment.End) {
            Text(
              text = "${NepaliUtils.np(totalTodayCount)} कार्य",
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
              color = NvcTheme.colors.accentIndigo,
            )
            Text(
              text = NepaliUtils.formatDuration(totalTodayMinutes),
              style = MaterialTheme.typography.labelMedium,
              color = NvcTheme.colors.textSecondary,
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(12.dp))

      // Quick search filter
      OutlinedTextField(
        value = searchQuery,
        onValueChange = { searchQuery = it },
        placeholder = { Text("कार्य खोज्नुहोस्…", style = MaterialTheme.typography.bodyMedium) },
        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
        trailingIcon = if (searchQuery.isNotEmpty()) {
          {
            IconButton(onClick = { searchQuery = "" }) {
              Icon(Icons.Rounded.Close, contentDescription = "खोज हटाउनुहोस्")
            }
          }
        } else null,
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
          focusedContainerColor = NvcTheme.colors.cardSurface,
          unfocusedContainerColor = NvcTheme.colors.cardSurface,
          focusedBorderColor = MaterialTheme.colorScheme.primary,
          unfocusedBorderColor = NvcTheme.colors.cardBorder,
        ),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("daily_search_input"),
      )

      Spacer(modifier = Modifier.height(14.dp))

      // Responsive Grid of 8 Daily Work Cards (darker tinted surfaces!)
      BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val columns = when {
          maxWidth >= 660.dp -> 4
          maxWidth >= 480.dp -> 3
          else -> 2
        }
        val rows = filteredTasks.chunked(columns)
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
          rows.forEach { rowItems ->
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              rowItems.forEach { task ->
                val badgeText = if (task.modalType == TaskModalType.OPEN_INQUIRY_SUBSCREEN) {
                  val (c, m) = inquiryTodaySummary
                  if (c > 0L || m > 0L) "आज: ${NepaliUtils.np(c)} कार्य" else task.subtitle
                } else {
                  val e = todayMap[task.key]
                  if (e != null) "आज: ${NepaliUtils.np(e.count)} कार्य • ${NepaliUtils.formatDuration(e.totalMinutes)}"
                  else task.subtitle
                }
                val hasEntryToday = if (task.modalType == TaskModalType.OPEN_INQUIRY_SUBSCREEN) {
                  inquiryTodaySummary.first > 0L || inquiryTodaySummary.second > 0L
                } else {
                  todayMap.containsKey(task.key)
                }

                DailyTaskCard(
                  task = task,
                  badgeText = badgeText,
                  hasEntryToday = hasEntryToday,
                  isFolder = task.modalType == TaskModalType.OPEN_INQUIRY_SUBSCREEN,
                  onClick = {
                    if (task.modalType == TaskModalType.OPEN_INQUIRY_SUBSCREEN) onOpenInquiry()
                    else onSelectTask(task)
                  },
                  modifier = Modifier
                    .weight(1f)
                    .testTag("task_card_${task.key}"),
                )
              }
              repeat(columns - rowItems.size) {
                Spacer(modifier = Modifier.weight(1f))
              }
            }
          }
        }
      }

      // Today's Saved Diary Entries List (with Edit / Delete)
      if (todayEntries.isNotEmpty()) {
        Spacer(modifier = Modifier.height(18.dp))
        DarkerCard(
          modifier = Modifier.fillMaxWidth(),
          containerColor = NvcTheme.colors.cardSurface,
        ) {
          Text(
            text = "आज सुरक्षित गरिएका कार्यहरू",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onBackground,
          )
          Spacer(modifier = Modifier.height(10.dp))
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            todayEntries.forEach { entry ->
              val def = NvcOrg.ALL_RECORDABLE_TASKS[entry.taskKey]
              Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = NvcTheme.colors.inputSurface,
                border = BorderStroke(1.dp, NvcTheme.colors.cardBorder),
                onClick = { if (def != null) onSelectTask(def) },
              ) {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = entry.taskName,
                      style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                      color = MaterialTheme.colorScheme.onBackground,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                      text = "${NepaliUtils.np(entry.count)} कार्य • ${NepaliUtils.formatDuration(entry.totalMinutes)}" +
                        if (entry.details.isNotEmpty()) " • ${entry.details.joinToString(", ")}" else "",
                      style = MaterialTheme.typography.bodySmall,
                      color = NvcTheme.colors.textSecondary,
                      maxLines = 2,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                  IconButton(
                    onClick = { onDeleteEntry(entry) },
                    modifier = Modifier.testTag("delete_entry_${entry.taskKey}"),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.DeleteOutline,
                      contentDescription = "हटाउनुहोस्",
                      tint = NvcTheme.colors.accentRose,
                      modifier = Modifier.size(20.dp),
                    )
                  }
                }
              }
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(16.dp))
    }
  }
}

@Composable
private fun InquirySubScreen(
  todayMap: Map<String, WorkEntry>,
  onBack: () -> Unit,
  onSelectTask: (TaskDefinition) -> Unit,
) {
  Column(
    modifier = Modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
      .padding(horizontal = 16.dp, vertical = 12.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Column(modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth()) {
      DarkerCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = NvcTheme.colors.tintEmerald,
        borderColor = NvcTheme.colors.accentEmerald.copy(alpha = 0.35f),
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          IconButton(
            onClick = onBack,
            modifier = Modifier.testTag("inquiry_back_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
              contentDescription = "पछाडि जानुहोस्",
              tint = MaterialTheme.colorScheme.onBackground,
            )
          }
          Column {
            Text(
              text = "उजुरी छानबिन",
              style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
              color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
              text = "छानबिन उप-कार्य छान्नुहोस्",
              style = MaterialTheme.typography.bodySmall,
              color = NvcTheme.colors.textSecondary,
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(14.dp))

      BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val columns = when {
          maxWidth >= 660.dp -> 4
          maxWidth >= 480.dp -> 3
          else -> 2
        }
        val rows = NvcOrg.INQUIRY_TASKS.chunked(columns)
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
          rows.forEach { rowItems ->
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              rowItems.forEach { task ->
                val e = todayMap[task.key]
                val badge = if (e != null) {
                  "आज: ${NepaliUtils.np(e.count)} कार्य • ${NepaliUtils.formatDuration(e.totalMinutes)}"
                } else {
                  "दर्ता गर्न थिच्नुहोस्"
                }
                DailyTaskCard(
                  task = task,
                  badgeText = badge,
                  hasEntryToday = e != null,
                  isFolder = false,
                  onClick = { onSelectTask(task) },
                  modifier = Modifier
                    .weight(1f)
                    .testTag("inquiry_card_${task.key}"),
                )
              }
              repeat(columns - rowItems.size) {
                Spacer(modifier = Modifier.weight(1f))
              }
            }
          }
        }
      }
      Spacer(modifier = Modifier.height(16.dp))
    }
  }
}

@Composable
private fun DailyTaskCard(
  task: TaskDefinition,
  badgeText: String,
  hasEntryToday: Boolean,
  isFolder: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val accentColor = accentForeground(task.accent)
  val cardSurface = accentCardSurface(task.accent)

  DarkerCard(
    modifier = modifier,
    containerColor = cardSurface,
    borderColor = if (hasEntryToday) accentColor.copy(alpha = 0.6f) else accentColor.copy(alpha = 0.28f),
    shape = RoundedCornerShape(20.dp),
    elevation = 2.dp,
    contentPadding = PaddingValues(14.dp),
    onClick = onClick,
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.Top,
    ) {
      TaskIconBadge(
        icon = task.icon,
        accentColor = accentColor,
        badgeSize = 44.dp,
        iconSize = 23.dp,
      )
      if (isFolder) {
        Icon(
          imageVector = Icons.Rounded.ChevronRight,
          contentDescription = null,
          tint = accentColor,
          modifier = Modifier.size(20.dp),
        )
      }
    }
    Spacer(modifier = Modifier.height(12.dp))
    Text(
      text = task.name,
      style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
      color = MaterialTheme.colorScheme.onBackground,
      maxLines = 2,
      minLines = 2,
      overflow = TextOverflow.Ellipsis,
    )
    Spacer(modifier = Modifier.height(4.dp))
    Text(
      text = badgeText,
      style = MaterialTheme.typography.labelSmall.copy(
        fontWeight = if (hasEntryToday) FontWeight.Bold else FontWeight.Normal,
      ),
      color = if (hasEntryToday) accentColor else NvcTheme.colors.textSecondary,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}
