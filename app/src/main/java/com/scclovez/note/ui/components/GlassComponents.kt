package com.scclovez.note.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.scclovez.note.R
import com.scclovez.note.domain.RelativeTimeBucket
import com.scclovez.note.domain.RelativeTimeCalculator
import com.scclovez.note.ui.navigation.Routes
import com.scclovez.note.ui.theme.LocalIsDarkTheme

@Composable
fun BentoGlowBackground(
    modifier: Modifier = Modifier,
    tintOverride: Color? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val baseColor = MaterialTheme.colorScheme.surface
    val primaryGlow = tintOverride ?: MaterialTheme.colorScheme.primary
    val tertiaryGlow = MaterialTheme.colorScheme.tertiary
    val secondaryGlow = MaterialTheme.colorScheme.secondary

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(baseColor)
            .drawBehind {
                val topAlpha = if (isDark) 0.16f else 0.13f
                val sideAlpha = if (isDark) 0.11f else 0.09f
                val bottomAlpha = if (isDark) 0.10f else 0.07f

                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(primaryGlow.copy(alpha = topAlpha), Color.Transparent),
                        center = Offset(size.width * 0.16f, size.height * 0.08f),
                        radius = size.width * 0.72f
                    ),
                    radius = size.width * 0.72f,
                    center = Offset(size.width * 0.16f, size.height * 0.08f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(tertiaryGlow.copy(alpha = sideAlpha), Color.Transparent),
                        center = Offset(size.width * 0.90f, size.height * 0.24f),
                        radius = size.width * 0.58f
                    ),
                    radius = size.width * 0.58f,
                    center = Offset(size.width * 0.90f, size.height * 0.24f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(secondaryGlow.copy(alpha = bottomAlpha), Color.Transparent),
                        center = Offset(size.width * 0.45f, size.height * 0.92f),
                        radius = size.width * 0.68f
                    ),
                    radius = size.width * 0.68f,
                    center = Offset(size.width * 0.45f, size.height * 0.92f)
                )
            },
        content = content
    )
}

@Composable
fun glassBorderBrush(isDark: Boolean, highlightColor: Color = MaterialTheme.colorScheme.primary): Brush {
    val topStart = if (isDark) Color.White.copy(alpha = 0.20f) else Color.White.copy(alpha = 0.92f)
    val mid = highlightColor.copy(alpha = if (isDark) 0.16f else 0.12f)
    val bottomEnd = if (isDark) Color.White.copy(alpha = 0.06f) else Color.Black.copy(alpha = 0.06f)
    return Brush.linearGradient(colors = listOf(topStart, mid, bottomEnd))
}

@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(22.dp),
    containerColor: Color? = null,
    elevation: Dp = 0.dp,
    borderHighlight: Color = MaterialTheme.colorScheme.primary,
    content: @Composable () -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val resolvedColor = containerColor ?: if (isDark) {
        MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.80f)
    } else {
        Color.White.copy(alpha = 0.82f)
    }

    Surface(
        modifier = modifier.then(
            if (elevation > 0.dp) {
                Modifier.shadow(
                    elevation = elevation,
                    shape = shape,
                    ambientColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                    spotColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                )
            } else {
                Modifier
            }
        ),
        shape = shape,
        color = resolvedColor,
        border = BorderStroke(1.dp, glassBorderBrush(isDark, borderHighlight)),
        content = content
    )
}

@Composable
fun SparkBrandBadge(modifier: Modifier = Modifier) {
    val primary = MaterialTheme.colorScheme.primary
    val tertiary = MaterialTheme.colorScheme.tertiary
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(34.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(primary, primary.copy(alpha = 0.78f), tertiary.copy(alpha = 0.85f))
                )
            )
    ) {
        Canvas(modifier = Modifier.size(20.dp)) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val outer = size.minDimension * 0.44f
            val inner = outer * 0.34f
            val path = Path().apply {
                moveTo(cx, cy - outer)
                lineTo(cx + inner, cy - inner)
                lineTo(cx + outer, cy)
                lineTo(cx + inner, cy + inner)
                lineTo(cx, cy + outer)
                lineTo(cx - inner, cy + inner)
                lineTo(cx - outer, cy)
                lineTo(cx - inner, cy - inner)
                close()
            }
            drawPath(path = path, color = Color.White)
        }
    }
}

private data class DockItem(
    val route: String,
    val labelRes: Int,
    val icon: ImageVector
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FloatingGlassDock(
    currentRoute: String?,
    onNavigate: (String) -> Unit,
    onCreateNote: (startWithChecklist: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    val haptic = LocalHapticFeedback.current
    var showCreateMenu by remember { mutableStateOf(false) }

    val items = remember {
        listOf(
            DockItem(Routes.HOME, R.string.nav_notes, Icons.Filled.Lightbulb),
            DockItem(Routes.TAGS, R.string.nav_tags, Icons.Filled.Tag),
            DockItem(Routes.VAULT, R.string.nav_vault, Icons.Filled.Inventory2),
            DockItem(Routes.SETTINGS, R.string.nav_settings, Icons.Filled.Settings)
        )
    }

    val dockBg = if (isDark) {
        MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.90f)
    } else {
        Color.White.copy(alpha = 0.90f)
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        GlassSurface(
            modifier = Modifier
                .weight(1f)
                .height(60.dp),
            shape = RoundedCornerShape(30.dp),
            containerColor = dockBg,
            elevation = 10.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                items.forEach { item ->
                    val selected = currentRoute == item.route
                    val pillColor by animateColorAsState(
                        targetValue = if (selected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            Color.Transparent
                        },
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                        label = "dockPillColor"
                    )
                    val contentColor by animateColorAsState(
                        targetValue = if (selected) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        label = "dockContentColor"
                    )
                    val scale by animateFloatAsState(
                        targetValue = if (selected) 1f else 0.96f,
                        animationSpec = spring(stiffness = Spring.StiffnessMedium),
                        label = "dockScale"
                    )

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .scale(scale)
                            .clip(RoundedCornerShape(24.dp))
                            .background(pillColor)
                            .combinedClickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {
                                    if (!selected) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onNavigate(item.route)
                                    }
                                }
                            )
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        ) {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = stringResource(item.labelRes),
                                tint = contentColor,
                                modifier = Modifier.size(20.dp)
                            )
                            if (selected) {
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = stringResource(item.labelRes),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = contentColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        Box {
            val primary = MaterialTheme.colorScheme.primary
            val tertiary = MaterialTheme.colorScheme.tertiary
            Surface(
                modifier = Modifier
                    .size(58.dp)
                    .shadow(
                        elevation = 12.dp,
                        shape = CircleShape,
                        ambientColor = primary.copy(alpha = 0.35f),
                        spotColor = primary.copy(alpha = 0.40f)
                    )
                    .clip(CircleShape)
                    .combinedClickable(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onCreateNote(false)
                        },
                        onLongClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            showCreateMenu = true
                        }
                    ),
                shape = CircleShape,
                color = Color.Transparent,
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f))
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(primary, primary.copy(alpha = 0.85f), tertiary.copy(alpha = 0.8f))
                            )
                        )
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = stringResource(R.string.fab_new_note),
                        tint = Color.White,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }

            DropdownMenu(
                expanded = showCreateMenu,
                onDismissRequest = { showCreateMenu = false }
            ) {
                DropdownMenuItem(
                    leadingIcon = { Icon(Icons.Filled.EditNote, contentDescription = null) },
                    text = { Text(stringResource(R.string.fab_new_note)) },
                    onClick = {
                        showCreateMenu = false
                        onCreateNote(false)
                    }
                )
                DropdownMenuItem(
                    leadingIcon = { Icon(Icons.Filled.Checklist, contentDescription = null) },
                    text = { Text(stringResource(R.string.fab_new_checklist)) },
                    onClick = {
                        showCreateMenu = false
                        onCreateNote(true)
                    }
                )
            }
        }
    }
}

enum class EmptyStateKind {
    NOTES,
    SEARCH,
    TAGS,
    ARCHIVE,
    TRASH
}

@Composable
fun SparkEmptyIllustration(
    kind: EmptyStateKind,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val cardBg = MaterialTheme.colorScheme.surfaceContainerHigh

    Canvas(modifier = modifier.size(128.dp)) {
        val w = size.width
        val h = size.height

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(primary.copy(alpha = 0.18f), Color.Transparent),
                center = Offset(w * 0.5f, h * 0.5f),
                radius = w * 0.48f
            ),
            radius = w * 0.48f,
            center = Offset(w * 0.5f, h * 0.5f)
        )

        when (kind) {
            EmptyStateKind.NOTES -> {
                // Back floating card
                drawRoundRect(
                    color = secondary.copy(alpha = 0.18f),
                    topLeft = Offset(w * 0.24f, h * 0.24f),
                    size = Size(w * 0.52f, h * 0.56f),
                    cornerRadius = CornerRadius(24f, 24f)
                )
                // Front glass note card
                drawRoundRect(
                    color = cardBg,
                    topLeft = Offset(w * 0.28f, h * 0.20f),
                    size = Size(w * 0.50f, h * 0.56f),
                    cornerRadius = CornerRadius(24f, 24f)
                )
                drawRoundRect(
                    color = primary.copy(alpha = 0.45f),
                    topLeft = Offset(w * 0.28f, h * 0.20f),
                    size = Size(w * 0.50f, h * 0.56f),
                    cornerRadius = CornerRadius(24f, 24f),
                    style = Stroke(width = 3f)
                )
                // Lines
                drawLine(
                    color = primary.copy(alpha = 0.65f),
                    start = Offset(w * 0.36f, h * 0.34f),
                    end = Offset(w * 0.64f, h * 0.34f),
                    strokeWidth = 6f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = secondary.copy(alpha = 0.45f),
                    start = Offset(w * 0.36f, h * 0.46f),
                    end = Offset(w * 0.68f, h * 0.46f),
                    strokeWidth = 5f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = secondary.copy(alpha = 0.35f),
                    start = Offset(w * 0.36f, h * 0.57f),
                    end = Offset(w * 0.56f, h * 0.57f),
                    strokeWidth = 5f,
                    cap = StrokeCap.Round
                )
                // Spark star
                val sx = w * 0.74f
                val sy = h * 0.24f
                val r = w * 0.09f
                val star = Path().apply {
                    moveTo(sx, sy - r)
                    lineTo(sx + r * 0.32f, sy - r * 0.32f)
                    lineTo(sx + r, sy)
                    lineTo(sx + r * 0.32f, sy + r * 0.32f)
                    lineTo(sx, sy + r)
                    lineTo(sx - r * 0.32f, sy + r * 0.32f)
                    lineTo(sx - r, sy)
                    lineTo(sx - r * 0.32f, sy - r * 0.32f)
                    close()
                }
                drawPath(star, color = tertiary)
            }
            EmptyStateKind.SEARCH -> {
                drawCircle(
                    color = cardBg,
                    radius = w * 0.22f,
                    center = Offset(w * 0.46f, h * 0.46f)
                )
                drawCircle(
                    color = primary,
                    radius = w * 0.22f,
                    center = Offset(w * 0.46f, h * 0.46f),
                    style = Stroke(width = 7f)
                )
                drawLine(
                    color = primary,
                    start = Offset(w * 0.61f, h * 0.61f),
                    end = Offset(w * 0.76f, h * 0.76f),
                    strokeWidth = 9f,
                    cap = StrokeCap.Round
                )
            }
            EmptyStateKind.TAGS -> {
                drawRoundRect(
                    color = primary.copy(alpha = 0.16f),
                    topLeft = Offset(w * 0.20f, h * 0.32f),
                    size = Size(w * 0.60f, h * 0.22f),
                    cornerRadius = CornerRadius(32f, 32f)
                )
                drawRoundRect(
                    color = tertiary.copy(alpha = 0.20f),
                    topLeft = Offset(w * 0.26f, h * 0.50f),
                    size = Size(w * 0.52f, h * 0.22f),
                    cornerRadius = CornerRadius(32f, 32f)
                )
                drawCircle(
                    color = primary,
                    radius = 7f,
                    center = Offset(w * 0.30f, h * 0.43f)
                )
            }
            EmptyStateKind.ARCHIVE -> {
                drawRoundRect(
                    color = cardBg,
                    topLeft = Offset(w * 0.22f, h * 0.32f),
                    size = Size(w * 0.56f, h * 0.42f),
                    cornerRadius = CornerRadius(20f, 20f)
                )
                drawRoundRect(
                    color = primary.copy(alpha = 0.6f),
                    topLeft = Offset(w * 0.18f, h * 0.26f),
                    size = Size(w * 0.64f, h * 0.12f),
                    cornerRadius = CornerRadius(14f, 14f)
                )
                drawLine(
                    color = primary,
                    start = Offset(w * 0.42f, h * 0.52f),
                    end = Offset(w * 0.58f, h * 0.52f),
                    strokeWidth = 6f,
                    cap = StrokeCap.Round
                )
            }
            EmptyStateKind.TRASH -> {
                drawRoundRect(
                    color = cardBg,
                    topLeft = Offset(w * 0.30f, h * 0.34f),
                    size = Size(w * 0.40f, h * 0.44f),
                    cornerRadius = CornerRadius(18f, 18f)
                )
                drawLine(
                    color = primary.copy(alpha = 0.65f),
                    start = Offset(w * 0.26f, h * 0.30f),
                    end = Offset(w * 0.74f, h * 0.30f),
                    strokeWidth = 7f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = secondary.copy(alpha = 0.5f),
                    start = Offset(w * 0.43f, h * 0.46f),
                    end = Offset(w * 0.43f, h * 0.66f),
                    strokeWidth = 5f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = secondary.copy(alpha = 0.5f),
                    start = Offset(w * 0.57f, h * 0.46f),
                    end = Offset(w * 0.57f, h * 0.66f),
                    strokeWidth = 5f,
                    cap = StrokeCap.Round
                )
            }
        }
    }
}

@Composable
fun formatRelativeTime(timestampMillis: Long): String {
    val bucket = remember(timestampMillis) {
        RelativeTimeCalculator.compute(timestampMillis)
    }
    return when (bucket) {
        RelativeTimeBucket.JustNow -> stringResource(R.string.time_just_now)
        is RelativeTimeBucket.MinutesAgo -> stringResource(R.string.time_minutes_ago, bucket.minutes)
        is RelativeTimeBucket.HoursAgo -> stringResource(R.string.time_hours_ago, bucket.hours)
        RelativeTimeBucket.Yesterday -> stringResource(R.string.time_yesterday)
        is RelativeTimeBucket.SameYearDate -> stringResource(R.string.time_same_year, bucket.month, bucket.day)
        is RelativeTimeBucket.OlderDate -> stringResource(R.string.time_older_date, bucket.year, bucket.month, bucket.day)
    }
}
