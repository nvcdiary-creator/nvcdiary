package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.NepaliUtils
import com.example.ui.theme.NvcTheme
import kotlin.math.max

data class ChartTrendPoint(
  val label: String,
  val fullDate: String,
  val minutes: Long,
)

data class CategorySlice(
  val name: String,
  val count: Long,
  val minutes: Long,
  val color: Color,
)

data class ComparisonItem(
  val id: String,
  val title: String,
  val subtitle: String,
  val count: Long,
  val minutes: Long,
  val badgeText: String? = null,
  val complaintAdded: Long = 0L,
  val complaintResolved: Long = 0L,
  val complaintActive: Long = 0L,
  val showComplaintStats: Boolean = false,
)

@Composable
fun InteractiveWorkloadBarChart(
  points: List<ChartTrendPoint>,
  modifier: Modifier = Modifier,
) {
  var selectedIdx by remember(points) { mutableIntStateOf(-1) }
  val maxMinutes = remember(points) { max(60L, points.maxOfOrNull { it.minutes } ?: 60L) }
  val primaryColor = MaterialTheme.colorScheme.primary
  val secondaryColor = MaterialTheme.colorScheme.secondary
  val accentColor = NvcTheme.colors.accentTeal
  val gridColor = NvcTheme.colors.cardBorder

  Column(modifier = modifier.fillMaxWidth()) {
    // Floating inspection pill when a bar is tapped
    val inspected = selectedIdx.takeIf { it in points.indices }?.let { points[it] }
    if (inspected != null) {
      Surface(
        shape = RoundedCornerShape(12.dp),
        color = NvcTheme.colors.tintIndigo,
        border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.35f)),
        modifier = Modifier.padding(bottom = 10.dp),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(
            text = inspected.fullDate,
            style = MaterialTheme.typography.labelMedium,
            color = NvcTheme.colors.textSecondary,
          )
          Text(
            text = NepaliUtils.formatDuration(inspected.minutes),
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = primaryColor,
          )
        }
      }
    }

    Box(
      modifier = Modifier
        .fillMaxWidth()
        .height(172.dp),
    ) {
      // Gridlines + Trend Line Overlay
      Canvas(modifier = Modifier.fillMaxSize().padding(bottom = 22.dp)) {
        val h = size.height
        val w = size.width
        listOf(0.25f, 0.5f, 0.75f, 1f).forEach { frac ->
          val y = h * (1f - frac)
          drawLine(
            color = gridColor.copy(alpha = 0.55f),
            start = Offset(0f, y),
            end = Offset(w, y),
            strokeWidth = 1.dp.toPx(),
          )
        }

        if (points.size > 1) {
          val stepX = w / points.size.toFloat()
          val path = Path()
          points.forEachIndexed { idx, p ->
            val x = stepX * idx + stepX / 2f
            val ratio = (p.minutes.toFloat() / maxMinutes.toFloat()).coerceIn(0f, 1f)
            val y = h - (h * ratio * 0.92f)
            if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
          }
          drawPath(
            path = path,
            color = accentColor.copy(alpha = 0.85f),
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
          )
          points.forEachIndexed { idx, p ->
            val x = stepX * idx + stepX / 2f
            val ratio = (p.minutes.toFloat() / maxMinutes.toFloat()).coerceIn(0f, 1f)
            val y = h - (h * ratio * 0.92f)
            drawCircle(
              color = Color.White,
              radius = 3.5.dp.toPx(),
              center = Offset(x, y),
            )
            drawCircle(
              color = if (idx == selectedIdx) secondaryColor else accentColor,
              radius = 2.2.dp.toPx(),
              center = Offset(x, y),
            )
          }
        }
      }

      // Interactive Bars
      Row(
        modifier = Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(if (points.size > 15) 2.dp else 6.dp),
        verticalAlignment = Alignment.Bottom,
      ) {
        points.forEachIndexed { idx, pt ->
          val frac = (pt.minutes.toFloat() / maxMinutes.toFloat()).coerceIn(0f, 1f)
          val animFrac by animateFloatAsState(
            targetValue = if (pt.minutes > 0L) max(0.06f, frac * 0.92f) else 0.03f,
            animationSpec = tween(400),
            label = "bar_$idx",
          )
          val isSelected = idx == selectedIdx
          Column(
            modifier = Modifier
              .weight(1f)
              .fillMaxHeight()
              .clickable { selectedIdx = if (isSelected) -1 else idx },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Bottom,
          ) {
            Box(
              modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
              contentAlignment = Alignment.BottomCenter,
            ) {
              Box(
                modifier = Modifier
                  .fillMaxWidth(if (points.size > 15) 0.78f else 0.62f)
                  .fillMaxHeight(animFrac)
                  .clip(RoundedCornerShape(topStart = 7.dp, topEnd = 7.dp))
                  .background(
                    if (pt.minutes == 0L) {
                      Brush.verticalGradient(listOf(gridColor.copy(alpha = 0.5f), gridColor.copy(alpha = 0.3f)))
                    } else if (isSelected) {
                      Brush.verticalGradient(listOf(secondaryColor, primaryColor))
                    } else {
                      Brush.verticalGradient(listOf(primaryColor.copy(alpha = 0.88f), secondaryColor.copy(alpha = 0.65f)))
                    }
                  ),
              )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
              text = pt.label,
              style = MaterialTheme.typography.labelSmall,
              color = if (isSelected) primaryColor else NvcTheme.colors.textMuted,
              fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
              maxLines = 1,
              textAlign = TextAlign.Center,
            )
          }
        }
      }
    }
  }
}

@Composable
fun CategoryDonutChart(
  slices: List<CategorySlice>,
  centerTitle: String,
  centerSubtitle: String,
  modifier: Modifier = Modifier,
) {
  val totalMinutes = remember(slices) { slices.sumOf { it.minutes }.coerceAtLeast(0L) }
  val emptyTrack = NvcTheme.colors.cardBorder

  Column(modifier = modifier.fillMaxWidth()) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(18.dp),
    ) {
      Box(
        modifier = Modifier.size(124.dp),
        contentAlignment = Alignment.Center,
      ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(8.dp)) {
          val strokeWidth = 18.dp.toPx()
          if (totalMinutes == 0L || slices.isEmpty()) {
            drawArc(
              color = emptyTrack,
              startAngle = 0f,
              sweepAngle = 360f,
              useCenter = false,
              style = Stroke(width = strokeWidth, cap = StrokeCap.Butt),
            )
          } else {
            var start = -90f
            slices.forEach { s ->
              val sweep = (s.minutes.toFloat() / totalMinutes.toFloat()) * 360f
              if (sweep > 0.5f) {
                drawArc(
                  color = s.color,
                  startAngle = start,
                  sweepAngle = (sweep - 2f).coerceAtLeast(1f),
                  useCenter = false,
                  style = Stroke(width = strokeWidth, cap = StrokeCap.Butt),
                )
              }
              start += sweep
            }
          }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          Text(
            text = centerTitle,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
          )
          Text(
            text = centerSubtitle,
            style = MaterialTheme.typography.labelSmall,
            color = NvcTheme.colors.textSecondary,
          )
        }
      }

      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        if (slices.isEmpty()) {
          Text(
            text = "यस अवधिमा कार्य अभिलेख छैन",
            style = MaterialTheme.typography.bodySmall,
            color = NvcTheme.colors.textSecondary,
          )
        } else {
          slices.take(5).forEach { s ->
            val pct = if (totalMinutes > 0L) ((s.minutes * 100f) / totalMinutes).toInt() else 0
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Box(
                modifier = Modifier
                  .size(9.dp)
                  .clip(CircleShape)
                  .background(s.color),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = s.name,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = "${NepaliUtils.np(pct)}%",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = NvcTheme.colors.textSecondary,
              )
            }
          }
        }
      }
    }

    if (slices.isNotEmpty()) {
      Spacer(modifier = Modifier.height(14.dp))
      val maxSliceMin = slices.maxOfOrNull { it.minutes }?.coerceAtLeast(1L) ?: 1L
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        slices.forEach { s ->
          val progress = (s.minutes.toFloat() / maxSliceMin.toFloat()).coerceIn(0f, 1f)
          Column(modifier = Modifier.fillMaxWidth()) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f),
              ) {
                Box(
                  modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(s.color),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = s.name,
                  style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                  color = MaterialTheme.colorScheme.onBackground,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              Text(
                text = "${NepaliUtils.np(s.count)} कार्य • ${NepaliUtils.formatDuration(s.minutes)}",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = NvcTheme.colors.textSecondary,
              )
            }
            Spacer(modifier = Modifier.height(4.dp))
            LinearProgressIndicator(
              progress = { progress },
              color = s.color,
              trackColor = NvcTheme.colors.cardBorder.copy(alpha = 0.45f),
              modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(99.dp)),
            )
          }
        }
      }
    }
  }
}

@Composable
fun ComparisonBarList(
  items: List<ComparisonItem>,
  accentColor: Color,
  emptyMessage: String,
  onItemClick: ((ComparisonItem) -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  if (items.isEmpty()) {
    Text(
      text = emptyMessage,
      style = MaterialTheme.typography.bodySmall,
      color = NvcTheme.colors.textSecondary,
      modifier = modifier,
    )
    return
  }

  val maxMin = items.maxOfOrNull { it.minutes }?.coerceAtLeast(1L) ?: 1L
  Column(
    modifier = modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    items.forEach { item ->
      val progress = (item.minutes.toFloat() / maxMin.toFloat()).coerceIn(0f, 1f)
      DarkerCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = NvcTheme.colors.cardElevated,
        shape = RoundedCornerShape(14.dp),
        elevation = 0.dp,
        contentPadding = PaddingValues(12.dp),
        onClick = onItemClick?.let { cb -> { cb(item) } },
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = item.title,
              style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
              color = MaterialTheme.colorScheme.onBackground,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            if (item.subtitle.isNotBlank()) {
              Text(
                text = item.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = NvcTheme.colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
          Spacer(modifier = Modifier.width(8.dp))
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            item.badgeText?.let { b ->
              StatusBadge(
                text = b,
                color = NvcTheme.colors.accentAmber,
                backgroundColor = NvcTheme.colors.tintAmber,
              )
            }
            Column(horizontalAlignment = Alignment.End) {
              Text(
                text = NepaliUtils.formatDuration(item.minutes),
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = accentColor,
              )
              Text(
                text = "${NepaliUtils.np(item.count)} कार्य",
                style = MaterialTheme.typography.labelSmall,
                color = NvcTheme.colors.textSecondary,
              )
            }
            if (onItemClick != null) {
              Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = NvcTheme.colors.textMuted,
                modifier = Modifier.size(18.dp),
              )
            }
          }
        }
        Spacer(modifier = Modifier.height(8.dp))
        LinearProgressIndicator(
          progress = { progress },
          color = accentColor,
          trackColor = NvcTheme.colors.cardBorder.copy(alpha = 0.5f),
          modifier = Modifier
            .fillMaxWidth()
            .height(6.dp)
            .clip(RoundedCornerShape(99.dp)),
        )
        if (item.showComplaintStats) {
          Spacer(modifier = Modifier.height(8.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            StatusBadge(
              text = "थप: ${NepaliUtils.np(item.complaintAdded)}",
              color = NvcTheme.colors.accentBlue,
              backgroundColor = NvcTheme.colors.tintBlue,
            )
            StatusBadge(
              text = "फर्छ्यौट: ${NepaliUtils.np(item.complaintResolved)}",
              color = NvcTheme.colors.accentEmerald,
              backgroundColor = NvcTheme.colors.tintEmerald,
            )
            StatusBadge(
              text = "चालु: ${NepaliUtils.np(item.complaintActive)}",
              color = NvcTheme.colors.accentAmber,
              backgroundColor = NvcTheme.colors.tintAmber,
            )
          }
        }
      }
    }
  }
}
