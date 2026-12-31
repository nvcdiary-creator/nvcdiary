package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.PersonOutline
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.core.NepaliUtils
import com.example.core.NvcOrg
import com.example.core.TaskDefinition
import com.example.data.AppThemeMode
import com.example.data.DashboardPeriod
import com.example.data.DetailModalType
import com.example.data.UserProfile
import com.example.data.WorkEntry
import com.example.ui.components.TaskIconBadge
import com.example.ui.components.UserProfileAvatar
import com.example.ui.components.accentForeground
import com.example.ui.components.rememberNepaliSpeechController
import com.example.ui.theme.NvcTheme
import kotlin.math.max
import kotlin.math.roundToInt

@Composable
fun CountEntryDialog(
  task: TaskDefinition,
  existingEntry: WorkEntry?,
  isSaving: Boolean,
  onDismiss: () -> Unit,
  onSave: (count: Long, hours: Long, minutes: Long) -> Unit,
) {
  var countText by remember(task.key, existingEntry) {
    mutableStateOf(existingEntry?.count?.takeIf { it > 0L }?.toString().orEmpty())
  }
  var hoursText by remember(task.key, existingEntry) {
    mutableStateOf(existingEntry?.hours?.takeIf { it > 0L }?.toString().orEmpty())
  }
  var minutesText by remember(task.key, existingEntry) {
    mutableStateOf(existingEntry?.minutes?.takeIf { it > 0L }?.toString().orEmpty())
  }
  var validationError by remember { mutableStateOf<String?>(null) }

  val accent = accentForeground(task.accent)
  val inputColors = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = NvcTheme.colors.inputSurface,
    unfocusedContainerColor = NvcTheme.colors.inputSurface,
    focusedBorderColor = accent,
    unfocusedBorderColor = NvcTheme.colors.cardBorder,
  )

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 20.dp),
      shape = RoundedCornerShape(24.dp),
      color = NvcTheme.colors.cardSurface,
      border = BorderStroke(1.dp, NvcTheme.colors.cardBorder),
      tonalElevation = 6.dp,
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(20.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          TaskIconBadge(icon = task.icon, accentColor = accent)
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = task.name,
              style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
              color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
              text = "आजको कार्य विवरण सेभ गर्नुहोस्",
              style = MaterialTheme.typography.bodySmall,
              color = NvcTheme.colors.textSecondary,
            )
          }
          IconButton(onClick = onDismiss) {
            Icon(Icons.Rounded.Close, contentDescription = "बन्द गर्नुहोस्")
          }
        }

        Spacer(modifier = Modifier.height(18.dp))

        Text(
          text = task.countLabel,
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(modifier = Modifier.height(6.dp))
        OutlinedTextField(
          value = countText,
          onValueChange = {
            countText = it.filter { ch -> ch.isDigit() }
            validationError = null
          },
          placeholder = { Text("१") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          shape = RoundedCornerShape(14.dp),
          colors = inputColors,
          modifier = Modifier.fillMaxWidth().testTag("entry_count_input"),
        )

        Spacer(modifier = Modifier.height(16.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          Icon(Icons.Rounded.Schedule, contentDescription = null, tint = NvcTheme.colors.textSecondary, modifier = Modifier.size(16.dp))
          Text("लागेको समय", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onBackground)
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
          OutlinedTextField(
            value = hoursText,
            onValueChange = { hoursText = it.filter { ch -> ch.isDigit() } },
            label = { Text("घण्टा") },
            placeholder = { Text("०") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            shape = RoundedCornerShape(14.dp),
            colors = inputColors,
            modifier = Modifier.weight(1f).testTag("entry_hours_input"),
          )
          OutlinedTextField(
            value = minutesText,
            onValueChange = {
              val digits = it.filter { ch -> ch.isDigit() }
              val num = digits.toIntOrNull()
              if (digits.isEmpty() || (num != null && num <= 59)) {
                minutesText = digits
              }
            },
            label = { Text("मिनेट") },
            placeholder = { Text("०") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            shape = RoundedCornerShape(14.dp),
            colors = inputColors,
            modifier = Modifier.weight(1f).testTag("entry_minutes_input"),
          )
        }

        AnimatedVisibility(visible = validationError != null) {
          Text(
            text = validationError.orEmpty(),
            style = MaterialTheme.typography.bodySmall,
            color = NvcTheme.colors.accentRose,
            modifier = Modifier.padding(top = 8.dp),
          )
        }

        Spacer(modifier = Modifier.height(22.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          OutlinedButton(
            onClick = onDismiss,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.weight(1f).height(48.dp),
          ) {
            Text("रद्द गर्नुहोस्")
          }
          Button(
            onClick = {
              val c = countText.toLongOrNull() ?: 0L
              if (c < 1L) {
                validationError = "कृपया कम्तीमा १ संख्या राख्नुहोस्।"
                return@Button
              }
              val h = hoursText.toLongOrNull() ?: 0L
              val m = (minutesText.toLongOrNull() ?: 0L).coerceIn(0L, 59L)
              onSave(c, h, m)
            },
            enabled = !isSaving,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
            modifier = Modifier.weight(1f).height(48.dp).testTag("entry_save_button"),
          ) {
            if (isSaving) {
              CircularProgressIndicator(Modifier.size(18.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
            } else {
              Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("सेभ गर्नुहोस्")
            }
          }
        }
      }
    }
  }
}

@Composable
fun MultiRowVoiceDialog(
  task: TaskDefinition,
  existingEntry: WorkEntry?,
  isSaving: Boolean,
  onDismiss: () -> Unit,
  onSave: (details: List<String>, hours: Long, minutes: Long) -> Unit,
) {
  val rows = remember(task.key, existingEntry) {
    mutableStateListOf<String>().apply {
      val saved = existingEntry?.details?.filter { it.isNotBlank() }.orEmpty()
      if (saved.isEmpty()) add("") else addAll(saved)
    }
  }
  var hoursText by remember(task.key, existingEntry) {
    mutableStateOf(existingEntry?.hours?.takeIf { it > 0L }?.toString().orEmpty())
  }
  var minutesText by remember(task.key, existingEntry) {
    mutableStateOf(existingEntry?.minutes?.takeIf { it > 0L }?.toString().orEmpty())
  }
  var validationError by remember { mutableStateOf<String?>(null) }

  val speech = rememberNepaliSpeechController { rowIdx, spokenText ->
    if (rowIdx in rows.indices) {
      val prev = rows[rowIdx]
      rows[rowIdx] = if (prev.isBlank()) spokenText else "$prev $spokenText"
      validationError = null
    }
  }

  DisposableEffect(Unit) {
    onDispose { speech.stopListening() }
  }

  val accent = accentForeground(task.accent)
  val inputColors = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = NvcTheme.colors.inputSurface,
    unfocusedContainerColor = NvcTheme.colors.inputSurface,
    focusedBorderColor = accent,
    unfocusedBorderColor = NvcTheme.colors.cardBorder,
  )

  Dialog(
    onDismissRequest = {
      speech.stopListening()
      onDismiss()
    },
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 20.dp)
        .heightIn(max = 640.dp),
      shape = RoundedCornerShape(24.dp),
      color = NvcTheme.colors.cardSurface,
      border = BorderStroke(1.dp, NvcTheme.colors.cardBorder),
      tonalElevation = 6.dp,
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(20.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          TaskIconBadge(icon = task.icon, accentColor = accent)
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = task.name,
              style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
              color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
              text = task.rowLabel.ifEmpty { "कामको विवरण" },
              style = MaterialTheme.typography.bodySmall,
              color = NvcTheme.colors.textSecondary,
            )
          }
          IconButton(onClick = {
            speech.stopListening()
            onDismiss()
          }) {
            Icon(Icons.Rounded.Close, contentDescription = "बन्द गर्नुहोस्")
          }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          rows.forEachIndexed { idx, value ->
            val isListening = speech.listeningIndex == idx
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              OutlinedTextField(
                value = value,
                onValueChange = {
                  rows[idx] = it
                  validationError = null
                },
                placeholder = { Text(task.rowLabel.ifEmpty { "कामको विवरण" }) },
                leadingIcon = {
                  IconButton(
                    onClick = { speech.toggleListening(idx) },
                    modifier = Modifier
                      .clip(CircleShape)
                      .background(if (isListening) NvcTheme.colors.accentRose else Color.Transparent)
                      .testTag("voice_mic_$idx"),
                  ) {
                    Icon(
                      imageVector = if (isListening) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                      contentDescription = "बोलेर लेख्नुहोस्",
                      tint = if (isListening) Color.White else MaterialTheme.colorScheme.primary,
                      modifier = Modifier.size(20.dp),
                    )
                  }
                },
                singleLine = false,
                maxLines = 3,
                shape = RoundedCornerShape(14.dp),
                colors = inputColors,
                modifier = Modifier.weight(1f).testTag("voice_row_input_$idx"),
              )
              if (rows.size > 1) {
                IconButton(
                  onClick = {
                    speech.stopListening()
                    rows.removeAt(idx)
                  },
                  modifier = Modifier.testTag("voice_remove_row_$idx"),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "हटाउनुहोस्",
                    tint = NvcTheme.colors.accentRose,
                  )
                }
              }
            }
          }
        }

        AnimatedVisibility(visible = speech.statusMessage.isNotBlank()) {
          Text(
            text = speech.statusMessage,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
            color = if (speech.listeningIndex >= 0) NvcTheme.colors.accentRose else MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(top = 6.dp),
          )
        }

        Spacer(modifier = Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
          OutlinedButton(
            onClick = { rows.add("") },
            shape = RoundedCornerShape(99.dp),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
            modifier = Modifier.height(48.dp).testTag("voice_add_row_button"),
          ) {
            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("थप विवरण", style = MaterialTheme.typography.labelLarge)
          }
        }

        Spacer(modifier = Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          Icon(Icons.Rounded.Schedule, contentDescription = null, tint = NvcTheme.colors.textSecondary, modifier = Modifier.size(16.dp))
          Text("लागेको समय", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onBackground)
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
          OutlinedTextField(
            value = hoursText,
            onValueChange = { hoursText = it.filter { ch -> ch.isDigit() } },
            label = { Text("घण्टा") },
            placeholder = { Text("०") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            shape = RoundedCornerShape(14.dp),
            colors = inputColors,
            modifier = Modifier.weight(1f).testTag("voice_hours_input"),
          )
          OutlinedTextField(
            value = minutesText,
            onValueChange = {
              val digits = it.filter { ch -> ch.isDigit() }
              val num = digits.toIntOrNull()
              if (digits.isEmpty() || (num != null && num <= 59)) {
                minutesText = digits
              }
            },
            label = { Text("मिनेट") },
            placeholder = { Text("०") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            shape = RoundedCornerShape(14.dp),
            colors = inputColors,
            modifier = Modifier.weight(1f).testTag("voice_minutes_input"),
          )
        }

        AnimatedVisibility(visible = validationError != null) {
          Text(
            text = validationError.orEmpty(),
            style = MaterialTheme.typography.bodySmall,
            color = NvcTheme.colors.accentRose,
            modifier = Modifier.padding(top = 8.dp),
          )
        }

        Spacer(modifier = Modifier.height(22.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          OutlinedButton(
            onClick = {
              speech.stopListening()
              onDismiss()
            },
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.weight(1f).height(48.dp),
          ) {
            Text("रद्द गर्नुहोस्")
          }
          Button(
            onClick = {
              val cleaned = rows.map { it.trim() }.filter { it.isNotEmpty() }
              if (cleaned.isEmpty()) {
                validationError = "कृपया कम्तीमा एउटा विवरण लेख्नुहोस् वा बोल्नुहोस्।"
                return@Button
              }
              speech.stopListening()
              val h = hoursText.toLongOrNull() ?: 0L
              val m = (minutesText.toLongOrNull() ?: 0L).coerceIn(0L, 59L)
              onSave(cleaned, h, m)
            },
            enabled = !isSaving,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.weight(1f).height(48.dp).testTag("voice_save_button"),
          ) {
            if (isSaving) {
              CircularProgressIndicator(Modifier.size(18.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
            } else {
              Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("सेभ गर्नुहोस्")
            }
          }
        }
      }
    }
  }
}

@Composable
fun DashboardDetailDialog(
  detailType: DetailModalType,
  period: DashboardPeriod,
  workEntries: List<WorkEntry>,
  onDismiss: () -> Unit,
) {
  val nowMs = remember { NepaliUtils.todayMs() }
  val (_, yearStartMs) = remember(nowMs) { NepaliUtils.last12MonthsBS(nowMs) }
  val fromMs = if (period == DashboardPeriod.YEAR) yearStartMs else nowMs - max(0, period.days - 1) * NepaliUtils.DAY_MS

  val isCount = detailType == DetailModalType.COUNT
  val list = remember(workEntries, fromMs, nowMs, isCount) {
    val agg = linkedMapOf<String, Pair<Long, Long>>()
    workEntries.filter {
      val ms = NepaliUtils.isoToUtcMs(it.day)
      ms in fromMs..nowMs
    }.forEach { e ->
      val prev = agg[e.taskName] ?: (0L to 0L)
      agg[e.taskName] = (prev.first + e.count) to (prev.second + e.totalMinutes)
    }
    agg.entries
      .map { Triple(it.key, it.value.first, it.value.second) }
      .filter { if (isCount) it.second > 0L else it.third > 0L }
      .sortedByDescending { if (isCount) it.second else it.third }
  }

  val totalSum = remember(list, isCount) { list.sumOf { if (isCount) it.second else it.third } }
  val maxVal = remember(list, isCount) { max(1L, list.maxOfOrNull { if (isCount) it.second else it.third } ?: 1L) }

  val palette = listOf(
    NvcTheme.colors.accentBlue,
    NvcTheme.colors.accentEmerald,
    NvcTheme.colors.accentAmber,
    NvcTheme.colors.accentViolet,
    NvcTheme.colors.accentMagenta,
    NvcTheme.colors.accentTeal,
  )

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 20.dp)
        .heightIn(max = 560.dp),
      shape = RoundedCornerShape(24.dp),
      color = NvcTheme.colors.cardSurface,
      border = BorderStroke(1.dp, NvcTheme.colors.cardBorder),
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(20.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = (if (isCount) "सम्पादित कार्य" else "लागेको समय") + " (${period.label})",
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.weight(1f),
          )
          IconButton(onClick = onDismiss) {
            Icon(Icons.Rounded.Close, contentDescription = "बन्द गर्नुहोस्")
          }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text = if (isCount) "जम्मा संख्या: ${NepaliUtils.np(totalSum)}"
          else "जम्मा समय: ${NepaliUtils.formatDuration(totalSum)}",
          style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
          color = MaterialTheme.colorScheme.primary,
        )
        Spacer(modifier = Modifier.height(14.dp))

        if (list.isEmpty()) {
          Text(
            text = "यस अवधिमा कुनै कार्य सेभ गरिएको छैन।",
            style = MaterialTheme.typography.bodyMedium,
            color = NvcTheme.colors.textSecondary,
          )
        } else {
          Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            list.forEachIndexed { idx, (name, count, minutes) ->
              val v = if (isCount) count else minutes
              val pct = if (totalSum > 0L) ((v.toDouble() / totalSum.toDouble()) * 100.0).roundToInt() else 0
              val barColor = palette[idx % palette.size]
              Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                  text = "$name: ${if (isCount) NepaliUtils.np(count) else NepaliUtils.formatDuration(minutes)} (${NepaliUtils.np(pct)}%)",
                  style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                  color = MaterialTheme.colorScheme.onBackground,
                  maxLines = 2,
                  overflow = TextOverflow.Ellipsis,
                )
                LinearProgressIndicator(
                  progress = { (v.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f) },
                  color = barColor,
                  trackColor = NvcTheme.colors.inputSurface,
                  modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(99.dp)),
                )
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(18.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
          Button(
            onClick = onDismiss,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.height(48.dp).testTag("detail_close_button"),
          ) {
            Text("बन्द गर्नुहोस्")
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileSettingsDialog(
  userEmail: String,
  profile: UserProfile,
  currentThemeMode: AppThemeMode,
  isSaving: Boolean,
  onSelectTheme: (AppThemeMode) -> Unit,
  onSaveProfile: (roleCode: String, divisionIndex: Int, branchIndex: Int, officerName: String) -> Unit,
  onOpenSuperAdmin: (() -> Unit)? = null,
  onSignOut: () -> Unit,
  onDismiss: () -> Unit,
  photoUrl: String? = null,
) {
  val isSuperAdmin = remember(userEmail) { NvcOrg.isSuperAdmin(userEmail) }
  var selectedRoleCode by remember(profile) { mutableStateOf(profile.roleCode) }
  var selectedDivIdx by remember(profile) { mutableIntStateOf(profile.divisionIndex.toInt().coerceIn(0, NvcOrg.DIVISIONS.lastIndex)) }
  var selectedBranchIdx by remember(profile) {
    mutableIntStateOf(profile.branchIndex.toInt().coerceIn(0, NvcOrg.DIVISIONS[selectedDivIdx].branches.lastIndex))
  }
  var officerName by remember(profile) { mutableStateOf(profile.officerName) }
  var nameError by remember { mutableStateOf<String?>(null) }

  var roleMenuOpen by remember { mutableStateOf(false) }
  var divMenuOpen by remember { mutableStateOf(false) }
  var branchMenuOpen by remember { mutableStateOf(false) }

  val currentDiv = NvcOrg.DIVISIONS.getOrElse(selectedDivIdx) { NvcOrg.DIVISIONS.first() }
  val currentBranch = currentDiv.branches.getOrElse(selectedBranchIdx) { currentDiv.branches.first() }
  val inputColors = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = NvcTheme.colors.inputSurface,
    unfocusedContainerColor = NvcTheme.colors.inputSurface,
    focusedBorderColor = MaterialTheme.colorScheme.primary,
    unfocusedBorderColor = NvcTheme.colors.cardBorder,
  )

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 20.dp)
        .heightIn(max = 680.dp),
      shape = RoundedCornerShape(24.dp),
      color = NvcTheme.colors.cardSurface,
      border = BorderStroke(1.dp, NvcTheme.colors.cardBorder),
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(20.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            UserProfileAvatar(
              photoUrl = photoUrl,
              displayName = profile.displayName,
              size = 44.dp,
            )
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "प्रोफाइल र सेटिङ्स",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground,
              )
              if (userEmail.isNotBlank()) {
                Text(
                  text = userEmail,
                  style = MaterialTheme.typography.bodySmall,
                  color = NvcTheme.colors.textSecondary,
                )
              }
            }
          }
          IconButton(onClick = onDismiss) {
            Icon(Icons.Rounded.Close, contentDescription = "बन्द गर्नुहोस्")
          }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Role (Editable only by Super Admin)
        Text("पद", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onBackground)
        Spacer(modifier = Modifier.height(4.dp))
        if (isSuperAdmin) {
          ExposedDropdownMenuBox(expanded = roleMenuOpen, onExpandedChange = { roleMenuOpen = it }) {
            OutlinedTextField(
              value = NvcOrg.roleLabel(selectedRoleCode),
              onValueChange = {},
              readOnly = true,
              leadingIcon = { Icon(Icons.Rounded.Badge, contentDescription = null) },
              trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = roleMenuOpen) },
              shape = RoundedCornerShape(12.dp),
              colors = inputColors,
              modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
            )
            ExposedDropdownMenu(expanded = roleMenuOpen, onDismissRequest = { roleMenuOpen = false }) {
              NvcOrg.ROLES.forEach { role ->
                DropdownMenuItem(
                  text = { Text(role.label) },
                  onClick = {
                    selectedRoleCode = role.code
                    nameError = null
                    roleMenuOpen = false
                  },
                )
              }
            }
          }
        } else {
          OutlinedTextField(
            value = "${NvcOrg.roleLabel(selectedRoleCode)} (Super Admin द्वारा निर्धारित)",
            onValueChange = {},
            readOnly = true,
            enabled = false,
            leadingIcon = { Icon(Icons.Rounded.Badge, contentDescription = null) },
            shape = RoundedCornerShape(12.dp),
            colors = inputColors,
            modifier = Modifier.fillMaxWidth(),
          )
        }

        if (selectedRoleCode in listOf("o", "b", "d")) {
          Spacer(modifier = Modifier.height(10.dp))
          Text("महाशाखा", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onBackground)
          Spacer(modifier = Modifier.height(4.dp))
          ExposedDropdownMenuBox(expanded = divMenuOpen, onExpandedChange = { divMenuOpen = it }) {
            OutlinedTextField(
              value = currentDiv.name,
              onValueChange = {},
              readOnly = true,
              trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = divMenuOpen) },
              shape = RoundedCornerShape(12.dp),
              colors = inputColors,
              modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
            )
            ExposedDropdownMenu(expanded = divMenuOpen, onDismissRequest = { divMenuOpen = false }) {
              NvcOrg.DIVISIONS.forEachIndexed { idx, div ->
                DropdownMenuItem(
                  text = { Text(div.name) },
                  onClick = {
                    selectedDivIdx = idx
                    selectedBranchIdx = 0
                    divMenuOpen = false
                  },
                )
              }
            }
          }
        }

        if (selectedRoleCode in listOf("o", "b")) {
          Spacer(modifier = Modifier.height(10.dp))
          Text("शाखा", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onBackground)
          Spacer(modifier = Modifier.height(4.dp))
          ExposedDropdownMenuBox(expanded = branchMenuOpen, onExpandedChange = { branchMenuOpen = it }) {
            OutlinedTextField(
              value = currentBranch,
              onValueChange = {},
              readOnly = true,
              trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = branchMenuOpen) },
              shape = RoundedCornerShape(12.dp),
              colors = inputColors,
              modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
            )
            ExposedDropdownMenu(expanded = branchMenuOpen, onDismissRequest = { branchMenuOpen = false }) {
              currentDiv.branches.forEachIndexed { idx, branch ->
                DropdownMenuItem(
                  text = { Text(branch) },
                  onClick = {
                    selectedBranchIdx = idx
                    branchMenuOpen = false
                  },
                )
              }
            }
          }
        }

        if (selectedRoleCode == "o") {
          Spacer(modifier = Modifier.height(10.dp))
          Text("अधिकृतको नाम", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onBackground)
          Spacer(modifier = Modifier.height(4.dp))
          OutlinedTextField(
            value = officerName,
            onValueChange = {
              officerName = it
              nameError = null
            },
            placeholder = { Text("आफ्नो पूरा नाम लेख्नुहोस्") },
            leadingIcon = { Icon(Icons.Rounded.PersonOutline, contentDescription = null) },
            isError = nameError != null,
            supportingText = nameError?.let { m -> { Text(m) } },
            singleLine = true,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
            shape = RoundedCornerShape(12.dp),
            colors = inputColors,
            modifier = Modifier.fillMaxWidth().testTag("settings_officer_name_input"),
          )
        }

        Spacer(modifier = Modifier.height(12.dp))
        Button(
          onClick = {
            if (selectedRoleCode == "o" && officerName.trim().isEmpty()) {
              nameError = "कृपया अधिकृतको नाम लेख्नुहोस्।"
              return@Button
            }
            onSaveProfile(selectedRoleCode, selectedDivIdx, selectedBranchIdx, officerName.trim())
          },
          enabled = !isSaving,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth().height(48.dp).testTag("settings_save_profile_button"),
        ) {
          Text("प्रोफाइल अपडेट गर्नुहोस्")
        }

        Spacer(modifier = Modifier.height(16.dp))
        HorizontalDivider(color = NvcTheme.colors.cardBorder)
        Spacer(modifier = Modifier.height(12.dp))

        // Theme Mode Selection
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          Icon(Icons.Rounded.DarkMode, contentDescription = null, tint = NvcTheme.colors.textSecondary, modifier = Modifier.size(18.dp))
          Text("थिम (Appearance)", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onBackground)
        }
        Spacer(modifier = Modifier.height(6.dp))
        AppThemeMode.entries.forEach { mode ->
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(10.dp))
              .clickable { onSelectTheme(mode) }
              .padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            RadioButton(
              selected = mode == currentThemeMode,
              onClick = { onSelectTheme(mode) },
            )
            Text(mode.label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onBackground)
          }
        }

        if (isSuperAdmin && onOpenSuperAdmin != null) {
          Spacer(modifier = Modifier.height(10.dp))
          OutlinedButton(
            onClick = {
              onDismiss()
              onOpenSuperAdmin()
            },
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().height(46.dp).testTag("open_super_admin_button"),
          ) {
            Icon(Icons.Rounded.Badge, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("प्रयोगकर्ता र भूमिका व्यवस्थापन (Super Admin)")
          }
        }

        Spacer(modifier = Modifier.height(12.dp))
        HorizontalDivider(color = NvcTheme.colors.cardBorder)
        Spacer(modifier = Modifier.height(10.dp))

        TextButton(
          onClick = onSignOut,
          colors = ButtonDefaults.textButtonColors(contentColor = NvcTheme.colors.accentRose),
          modifier = Modifier.fillMaxWidth().height(48.dp).testTag("sign_out_button"),
        ) {
          Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("बाहिर निस्कनुहोस्", style = MaterialTheme.typography.labelLarge)
        }
      }
    }
  }
}
