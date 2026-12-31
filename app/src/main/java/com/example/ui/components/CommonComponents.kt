package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.TaskAccent
import com.example.ui.theme.NvcTheme

@Composable
fun accentForeground(accent: TaskAccent): Color = when (accent) {
  TaskAccent.BLUE -> NvcTheme.colors.accentBlue
  TaskAccent.EMERALD -> NvcTheme.colors.accentEmerald
  TaskAccent.VIOLET -> NvcTheme.colors.accentViolet
  TaskAccent.MAGENTA -> NvcTheme.colors.accentMagenta
  TaskAccent.AMBER -> NvcTheme.colors.accentAmber
  TaskAccent.TEAL -> NvcTheme.colors.accentTeal
  TaskAccent.INDIGO -> NvcTheme.colors.accentIndigo
  TaskAccent.SLATE -> NvcTheme.colors.textSecondary
}

@Composable
fun accentCardSurface(accent: TaskAccent): Color = when (accent) {
  TaskAccent.BLUE -> NvcTheme.colors.tintBlue
  TaskAccent.EMERALD -> NvcTheme.colors.tintEmerald
  TaskAccent.VIOLET -> NvcTheme.colors.tintViolet
  TaskAccent.MAGENTA -> NvcTheme.colors.tintRose
  TaskAccent.AMBER -> NvcTheme.colors.tintAmber
  TaskAccent.TEAL -> NvcTheme.colors.tintTeal
  TaskAccent.INDIGO -> NvcTheme.colors.tintIndigo
  TaskAccent.SLATE -> NvcTheme.colors.tintSlate
}

/**
 * Reusable elevated card surface deliberately darker than the page background
 * so Dashboard, Daily Work, and Complaint Status cards stand out unmistakably.
 */
@Composable
fun DarkerCard(
  modifier: Modifier = Modifier,
  containerColor: Color = NvcTheme.colors.cardSurface,
  borderColor: Color = NvcTheme.colors.cardBorder,
  shape: Shape = RoundedCornerShape(18.dp),
  elevation: Dp = 1.dp,
  contentPadding: PaddingValues = PaddingValues(16.dp),
  onClick: (() -> Unit)? = null,
  content: @Composable ColumnScope.() -> Unit,
) {
  val baseModifier = if (onClick != null) {
    modifier
      .clip(shape)
      .clickable(onClick = onClick)
  } else {
    modifier
  }
  Surface(
    modifier = baseModifier,
    shape = shape,
    color = containerColor,
    tonalElevation = elevation,
    shadowElevation = elevation,
    border = BorderStroke(1.dp, borderColor),
  ) {
    Column(modifier = Modifier.padding(contentPadding), content = content)
  }
}

@Composable
fun TaskIconBadge(
  icon: ImageVector,
  accentColor: Color,
  modifier: Modifier = Modifier,
  badgeSize: Dp = 42.dp,
  iconSize: Dp = 22.dp,
) {
  Box(
    modifier = modifier
      .size(badgeSize)
      .clip(RoundedCornerShape(13.dp))
      .background(accentColor.copy(alpha = if (NvcTheme.colors.isDark) 0.22f else 0.16f)),
    contentAlignment = Alignment.Center,
  ) {
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = accentColor,
      modifier = Modifier.size(iconSize),
    )
  }
}

@Composable
fun <T> PeriodPillBar(
  items: List<T>,
  selected: T,
  label: (T) -> String,
  onSelect: (T) -> Unit,
  modifier: Modifier = Modifier,
  testTagPrefix: String = "period",
) {
  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(14.dp),
    color = NvcTheme.colors.cardSurface,
    border = BorderStroke(1.dp, NvcTheme.colors.cardBorder),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(4.dp),
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      items.forEachIndexed { idx, item ->
        val isSelected = item == selected
        val bg by animateColorAsState(
          targetValue = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
          label = "pill_bg",
        )
        val fg by animateColorAsState(
          targetValue = if (isSelected) MaterialTheme.colorScheme.onPrimary else NvcTheme.colors.textSecondary,
          label = "pill_fg",
        )
        Box(
          modifier = Modifier
            .weight(1f)
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .clickable { onSelect(item) }
            .padding(vertical = 10.dp, horizontal = 4.dp)
            .testTag("${testTagPrefix}_$idx"),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = label(item),
            style = MaterialTheme.typography.labelMedium.copy(
              fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            ),
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }
  }
}

@Composable
fun UserProfileAvatar(
  photoUrl: String?,
  displayName: String,
  modifier: Modifier = Modifier,
  size: Dp = 36.dp,
) {
  var imageFailed by remember(photoUrl) { mutableStateOf(false) }
  val initials = remember(displayName) {
    displayName.trim()
      .split(" ", ",")
      .map { it.trim() }
      .firstOrNull { it.isNotEmpty() }
      ?.take(1)
      .orEmpty()
  }

  Box(
    modifier = modifier
      .size(size)
      .clip(CircleShape)
      .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f))
      .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.30f), CircleShape),
    contentAlignment = Alignment.Center,
  ) {
    if (!photoUrl.isNullOrBlank() && !imageFailed) {
      AsyncImage(
        model = photoUrl,
        contentDescription = "प्रोफाइल फोटो",
        contentScale = ContentScale.Crop,
        onError = { imageFailed = true },
        modifier = Modifier
          .size(size)
          .clip(CircleShape),
      )
    } else if (initials.isNotEmpty()) {
      Text(
        text = initials,
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
        color = MaterialTheme.colorScheme.primary,
      )
    } else {
      Icon(
        imageVector = Icons.Rounded.Person,
        contentDescription = "प्रोफाइल",
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(size * 0.55f),
      )
    }
  }
}

@Composable
fun NvcTopHeader(
  displayName: String,
  roleLabel: String,
  bsDateToday: String,
  onProfileClick: () -> Unit,
  photoUrl: String? = null,
  modifier: Modifier = Modifier,
) {
  DarkerCard(
    modifier = modifier.fillMaxWidth(),
    containerColor = NvcTheme.colors.cardSurface,
    shape = RoundedCornerShape(18.dp),
    elevation = 2.dp,
    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
    onClick = onProfileClick,
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .testTag("profile_header_button"),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Image(
        painter = painterResource(id = R.drawable.nvc_logo),
        contentDescription = "NVC Diary लोगो",
        contentScale = ContentScale.Crop,
        modifier = Modifier
          .size(40.dp)
          .clip(RoundedCornerShape(5.dp))
          .background(Color.White),
      )
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = displayName,
          style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
          color = MaterialTheme.colorScheme.onBackground,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = "$roleLabel • $bsDateToday",
            style = MaterialTheme.typography.bodySmall,
            color = NvcTheme.colors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
          )
        }
      }
      UserProfileAvatar(
        photoUrl = photoUrl,
        displayName = displayName,
        size = 38.dp,
      )
      Icon(
        imageVector = Icons.Rounded.KeyboardArrowDown,
        contentDescription = null,
        tint = NvcTheme.colors.textMuted,
        modifier = Modifier.size(18.dp),
      )
    }
  }
}

@Composable
fun NepaliEmptyState(
  icon: ImageVector,
  title: String,
  subtitle: String,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier
      .fillMaxWidth()
      .padding(vertical = 20.dp, horizontal = 12.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center,
  ) {
    Box(
      modifier = Modifier
        .size(48.dp)
        .clip(CircleShape)
        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(24.dp),
      )
    }
    Spacer(modifier = Modifier.height(10.dp))
    Text(
      text = title,
      style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
      color = MaterialTheme.colorScheme.onBackground,
      textAlign = TextAlign.Center,
    )
    if (subtitle.isNotBlank()) {
      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = NvcTheme.colors.textSecondary,
        textAlign = TextAlign.Center,
      )
    }
  }
}

@Composable
fun StatusBadge(
  text: String,
  color: Color,
  backgroundColor: Color,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(99.dp),
    color = backgroundColor,
    border = BorderStroke(1.dp, color.copy(alpha = 0.28f)),
  ) {
    Text(
      text = text,
      style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
      color = color,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
    )
  }
}

@Composable
fun SyncBadge(modifier: Modifier = Modifier) {
  // Kept as a no-op/clean badge placeholder only if referenced, without Firebase branding
  StatusBadge(
    text = "सक्रिय",
    color = NvcTheme.colors.accentEmerald,
    backgroundColor = NvcTheme.colors.tintEmerald,
    modifier = modifier,
  )
}
