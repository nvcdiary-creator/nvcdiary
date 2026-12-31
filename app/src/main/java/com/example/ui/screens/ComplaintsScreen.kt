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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.NepaliUtils
import com.example.core.WorkloadAnalytics
import com.example.data.ComplaintPeriod
import com.example.data.ComplaintStatusLog
import com.example.data.EmployeeWorkloadBundle
import com.example.ui.components.DarkerCard
import com.example.ui.components.NepaliEmptyState
import com.example.ui.components.PeriodPillBar
import com.example.ui.components.StatusBadge
import com.example.ui.components.TaskIconBadge
import com.example.ui.theme.NvcTheme
import kotlin.math.max

@Composable
fun ComplaintsScreen(
  readOnly: Boolean,
  statusLogs: List<ComplaintStatusLog>,
  selectedPeriod: ComplaintPeriod,
  statusMessage: String,
  isSaving: Boolean,
  onPeriodChange: (ComplaintPeriod) -> Unit,
  onAddLog: (logType: String, amount: Long, clearInput: () -> Unit) -> Unit,
  onUndoLast: () -> Unit,
  ownStatusLogsCount: Int = statusLogs.size,
  subordinateBundles: List<EmployeeWorkloadBundle> = emptyList(),
  modifier: Modifier = Modifier,
) {
  val nowMs = remember { NepaliUtils.todayMs() }
  val fromMs = nowMs - max(0, selectedPeriod.days - 1) * NepaliUtils.DAY_MS

  val bsDateRangeText = remember(selectedPeriod, nowMs, fromMs) {
    if (selectedPeriod.days == 0) NepaliUtils.toBS(nowMs)
    else "${NepaliUtils.toBS(fromMs)} देखि ${NepaliUtils.toBS(nowMs)} सम्म"
  }

  val totalAdded = remember(statusLogs) { statusLogs.filter { it.logType == "added" }.sumOf { it.amount } }
  val totalDone = remember(statusLogs) { statusLogs.filter { it.logType == "resolved" }.sumOf { it.amount } }
  val activeRemaining = (totalAdded - totalDone).coerceAtLeast(0L)

  val periodAdded = remember(statusLogs, fromMs) {
    statusLogs.filter { it.logType == "added" && it.dayMs >= fromMs }.sumOf { it.amount }
  }
  val periodDone = remember(statusLogs, fromMs) {
    statusLogs.filter { it.logType == "resolved" && it.dayMs >= fromMs }.sumOf { it.amount }
  }

  var addedInput by remember { mutableStateOf("") }
  var resolvedInput by remember { mutableStateOf("") }

  Column(
    modifier = modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
      .padding(horizontal = 16.dp, vertical = 12.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Column(modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth()) {
      PeriodPillBar(
        items = ComplaintPeriod.entries,
        selected = selectedPeriod,
        label = { it.label },
        onSelect = onPeriodChange,
        testTagPrefix = "complaint_period",
      )

      Spacer(modifier = Modifier.height(12.dp))

      // BS Date chip card
      DarkerCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = NvcTheme.colors.cardSurface,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        shape = RoundedCornerShape(14.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.Center,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            imageVector = Icons.Rounded.CalendarMonth,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = bsDateRangeText,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
          )
        }
      }

      Spacer(modifier = Modifier.height(14.dp))

      // 3 Darker Tinted Stat Cards
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        ComplaintStatCard(
          label = "कुल उजुरी",
          value = NepaliUtils.np(totalAdded),
          icon = Icons.Rounded.Description,
          tint = NvcTheme.colors.tintBlue,
          accent = NvcTheme.colors.accentBlue,
          modifier = Modifier.weight(1f),
        )
        ComplaintStatCard(
          label = "चालु उजुरी",
          value = NepaliUtils.np(activeRemaining),
          icon = Icons.Rounded.HourglassTop,
          tint = NvcTheme.colors.tintAmber,
          accent = NvcTheme.colors.accentAmber,
          modifier = Modifier.weight(1f),
        )
        ComplaintStatCard(
          label = "फर्छ्यौट भएका",
          value = NepaliUtils.np(totalDone),
          icon = Icons.Rounded.CheckCircle,
          tint = NvcTheme.colors.tintEmerald,
          accent = NvcTheme.colors.accentEmerald,
          modifier = Modifier.weight(1f),
        )
      }

      Spacer(modifier = Modifier.height(14.dp))

      // Numeric Stepper Entry Cards (Hidden in read-only mode)
      if (!readOnly) {
        StepperEntryCard(
          title = "${selectedPeriod.word} थप उजुरी",
          helperText = "${selectedPeriod.word} जम्मा थप: ${NepaliUtils.np(periodAdded)}",
          valueText = addedInput,
          accentColor = NvcTheme.colors.accentBlue,
          enabled = !isSaving,
          testTagPrefix = "added",
          onValueChange = { addedInput = it.filter { ch -> ch.isDigit() } },
          onStep = { delta ->
            val current = addedInput.toLongOrNull() ?: 0L
            addedInput = (current + delta).coerceAtLeast(0L).let { if (it == 0L) "" else it.toString() }
          },
          onSubmit = {
            val num = addedInput.toLongOrNull() ?: 0L
            onAddLog("added", num) { addedInput = "" }
          },
        )

        Spacer(modifier = Modifier.height(12.dp))

        StepperEntryCard(
          title = "${selectedPeriod.word} फर्छ्यौट उजुरी",
          helperText = "${selectedPeriod.word} जम्मा फर्छ्यौट: ${NepaliUtils.np(periodDone)}",
          valueText = resolvedInput,
          accentColor = NvcTheme.colors.accentEmerald,
          enabled = !isSaving,
          testTagPrefix = "resolved",
          onValueChange = { resolvedInput = it.filter { ch -> ch.isDigit() } },
          onStep = { delta ->
            val current = resolvedInput.toLongOrNull() ?: 0L
            resolvedInput = (current + delta).coerceAtLeast(0L).let { if (it == 0L) "" else it.toString() }
          },
          onSubmit = {
            val num = resolvedInput.toLongOrNull() ?: 0L
            onAddLog("resolved", num) { resolvedInput = "" }
          },
        )
      }

      AnimatedVisibility(visible = statusMessage.isNotBlank()) {
        Surface(
          modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp),
          shape = RoundedCornerShape(12.dp),
          color = NvcTheme.colors.tintRose,
          border = BorderStroke(1.dp, NvcTheme.colors.accentRose.copy(alpha = 0.4f)),
        ) {
          Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.ErrorOutline,
              contentDescription = null,
              tint = NvcTheme.colors.accentRose,
              modifier = Modifier.size(18.dp),
            )
            Text(
              text = statusMessage,
              style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
              color = NvcTheme.colors.accentRose,
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(14.dp))

      // Prominent Remaining Card (बाँकी उजुरी)
      DarkerCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = NvcTheme.colors.tintIndigo,
        borderColor = NvcTheme.colors.accentIndigo.copy(alpha = 0.45f),
        shape = RoundedCornerShape(20.dp),
        contentPadding = PaddingValues(vertical = 18.dp, horizontal = 16.dp),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth(),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Text(
            text = "बाँकी उजुरी",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = NvcTheme.colors.textSecondary,
          )
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = NepaliUtils.np(activeRemaining),
            style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.primary,
          )
        }
      }

      if (!readOnly && ownStatusLogsCount > 0) {
        Spacer(modifier = Modifier.height(8.dp))
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
          TextButton(
            onClick = onUndoLast,
            enabled = !isSaving,
            modifier = Modifier.testTag("undo_status_button"),
          ) {
            Icon(Icons.Rounded.Undo, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("मेरो पछिल्लो इन्ट्री हटाउनुहोस्", style = MaterialTheme.typography.labelLarge)
          }
        }
      }

      // Subordinate Complaint Breakdown (for Centre Chief, Division Chief, Branch Chief)
      val subSummaries = remember(subordinateBundles, fromMs) {
        WorkloadAnalytics.complaintSummaryByBundle(subordinateBundles, fromMs)
      }
      if (subSummaries.isNotEmpty()) {
        Spacer(modifier = Modifier.height(14.dp))
        DarkerCard(
          modifier = Modifier.fillMaxWidth(),
          containerColor = NvcTheme.colors.cardSurface,
        ) {
          Text(
            text = "मातहत कर्मचारी अनुसार उजुरी सारांश",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onBackground,
          )
          Spacer(modifier = Modifier.height(10.dp))
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            subSummaries.forEach { item ->
              Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = NvcTheme.colors.inputSurface,
                border = BorderStroke(1.dp, NvcTheme.colors.cardBorder),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = item.title,
                      style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                      color = MaterialTheme.colorScheme.onBackground,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                      text = "${selectedPeriod.word} थप: ${NepaliUtils.np(item.count)} • फर्छ्यौट: ${NepaliUtils.np(item.minutes)}",
                      style = MaterialTheme.typography.labelSmall,
                      color = NvcTheme.colors.textSecondary,
                    )
                  }
                  item.badgeText?.let { b ->
                    StatusBadge(
                      text = b,
                      color = NvcTheme.colors.accentAmber,
                      backgroundColor = NvcTheme.colors.tintAmber,
                    )
                  }
                }
              }
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(14.dp))

      // Recent Status Logs History
      DarkerCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = NvcTheme.colors.cardSurface,
      ) {
        Text(
          text = "पछिल्ला उजुरी प्रविष्टिहरू",
          style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
          color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(modifier = Modifier.height(10.dp))
        if (statusLogs.isEmpty()) {
          NepaliEmptyState(
            icon = Icons.Rounded.History,
            title = "अहिलेसम्म कुनै उजुरी इन्ट्री छैन।",
            subtitle = "माथिबाट थप वा फर्छ्यौट उजुरी संख्या दर्ता गर्नुहोस्।",
          )
        } else {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            statusLogs.asReversed().take(10).forEach { log ->
              val isAdded = log.logType == "added"
              val badgeColor = if (isAdded) NvcTheme.colors.accentBlue else NvcTheme.colors.accentEmerald
              Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = NvcTheme.colors.inputSurface,
                border = BorderStroke(1.dp, NvcTheme.colors.cardBorder),
              ) {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Column {
                    Text(
                      text = if (isAdded) "थप उजुरी" else "फर्छ्यौट उजुरी",
                      style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                      color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                      text = log.bsDate,
                      style = MaterialTheme.typography.labelSmall,
                      color = NvcTheme.colors.textMuted,
                    )
                  }
                  Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = badgeColor.copy(alpha = 0.14f),
                  ) {
                    Text(
                      text = (if (isAdded) "+" else "✓ ") + NepaliUtils.np(log.amount),
                      style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                      color = badgeColor,
                      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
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
private fun ComplaintStatCard(
  label: String,
  value: String,
  icon: ImageVector,
  tint: Color,
  accent: Color,
  modifier: Modifier = Modifier,
) {
  DarkerCard(
    modifier = modifier,
    containerColor = tint,
    borderColor = accent.copy(alpha = 0.36f),
    shape = RoundedCornerShape(18.dp),
    contentPadding = PaddingValues(vertical = 14.dp, horizontal = 8.dp),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth(),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      TaskIconBadge(
        icon = icon,
        accentColor = accent,
        badgeSize = 36.dp,
        iconSize = 19.dp,
      )
      Spacer(modifier = Modifier.height(8.dp))
      Text(
        text = value,
        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
        color = MaterialTheme.colorScheme.onBackground,
        maxLines = 1,
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = NvcTheme.colors.textSecondary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        textAlign = TextAlign.Center,
      )
    }
  }
}

@Composable
private fun StepperEntryCard(
  title: String,
  helperText: String,
  valueText: String,
  accentColor: Color,
  enabled: Boolean,
  testTagPrefix: String,
  onValueChange: (String) -> Unit,
  onStep: (Long) -> Unit,
  onSubmit: () -> Unit,
) {
  DarkerCard(
    modifier = Modifier.fillMaxWidth(),
    containerColor = NvcTheme.colors.cardSurface,
    contentPadding = PaddingValues(14.dp),
  ) {
    Text(
      text = title,
      style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
      color = MaterialTheme.colorScheme.onBackground,
    )
    Spacer(modifier = Modifier.height(8.dp))
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      OutlinedTextField(
        value = valueText,
        onValueChange = onValueChange,
        placeholder = { Text("०") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(
          keyboardType = KeyboardType.Number,
          imeAction = ImeAction.Done,
        ),
        keyboardActions = KeyboardActions(onDone = { onSubmit() }),
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
          focusedContainerColor = NvcTheme.colors.inputSurface,
          unfocusedContainerColor = NvcTheme.colors.inputSurface,
          focusedBorderColor = accentColor,
          unfocusedBorderColor = NvcTheme.colors.cardBorder,
        ),
        modifier = Modifier
          .weight(1f)
          .testTag("${testTagPrefix}_input"),
      )

      StepSquareButton(
        icon = Icons.Rounded.KeyboardArrowUp,
        contentDescription = "बढाउनुहोस्",
        onClick = { onStep(1L) },
        modifier = Modifier.testTag("${testTagPrefix}_inc"),
      )
      StepSquareButton(
        icon = Icons.Rounded.KeyboardArrowDown,
        contentDescription = "घटाउनुहोस्",
        onClick = { onStep(-1L) },
        modifier = Modifier.testTag("${testTagPrefix}_dec"),
      )

      Button(
        onClick = onSubmit,
        enabled = enabled,
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(containerColor = accentColor),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
        modifier = Modifier
          .height(52.dp)
          .testTag("${testTagPrefix}_submit"),
      ) {
        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text("थप्नुहोस्", style = MaterialTheme.typography.labelLarge)
      }
    }
    Spacer(modifier = Modifier.height(6.dp))
    Text(
      text = helperText,
      style = MaterialTheme.typography.bodySmall,
      color = NvcTheme.colors.textSecondary,
    )
  }
}

@Composable
private fun StepSquareButton(
  icon: ImageVector,
  contentDescription: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier
      .minimumInteractiveComponentSize()
      .size(48.dp)
      .clip(RoundedCornerShape(12.dp))
      .clickable(onClick = onClick),
    shape = RoundedCornerShape(12.dp),
    color = NvcTheme.colors.inputSurface,
    border = BorderStroke(1.dp, NvcTheme.colors.cardBorder),
  ) {
    Box(contentAlignment = Alignment.Center) {
      Icon(
        imageVector = icon,
        contentDescription = contentDescription,
        tint = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.size(22.dp),
      )
    }
  }
}
