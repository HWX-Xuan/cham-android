package io.github.hwx_xuan.cham.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import io.github.hwx_xuan.cham.R
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Circular country flag from the bundled circle-flags set with crisp tonal ring. */
@Composable
fun Flag(code: String, size: Dp = 44.dp, modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(size)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest),
        contentAlignment = Alignment.Center,
    ) {
        AsyncImage(
            model = "file:///android_asset/flags/circle/${code.lowercase()}.png",
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(size)
                .clip(CircleShape),
        )
    }
}

/**
 * Material 3 Expressive 12-petal Scallop ("Cookie 12") brand badge wrapping the
 * chameleon launcher foreground.
 */
@Composable
fun BrandMark(size: Dp = 48.dp, modifier: Modifier = Modifier) {
    val badgeColor = MaterialTheme.colorScheme.primaryContainer
    val ringColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val cx = this.size.width / 2f
            val cy = this.size.height / 2f
            val baseR = this.size.minDimension * 0.44f
            val amp = this.size.minDimension * 0.055f
            val steps = 96
            val path = Path()
            for (i in 0..steps) {
                val theta = (i.toFloat() / steps) * (2.0 * PI)
                val r = baseR + amp * cos(12.0 * theta).toFloat()
                val x = cx + r * cos(theta).toFloat()
                val y = cy + r * sin(theta).toFloat()
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            path.close()
            drawPath(path = path, color = badgeColor)
            drawPath(path = path, color = ringColor, style = Stroke(width = 1.5.dp.toPx()))
        }
        Image(
            painter = painterResource(R.mipmap.ic_launcher_foreground),
            contentDescription = null,
            modifier = Modifier.size(size * 0.78f),
        )
    }
}

/**
 * Material 3 Expressive Linear Wavy Progress Indicator: an animated rounded sine
 * wave that replaces stiff flat progress bars during IP detection or switching.
 */
@Composable
fun ExpressiveWavyIndicator(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
    trackColor: Color = MaterialTheme.colorScheme.secondaryContainer,
) {
    val transition = rememberInfiniteTransition(label = "wavy")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1050, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "phase",
    )

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(14.dp),
    ) {
        val midY = size.height / 2f
        val strokePx = 3.5.dp.toPx()
        val ampPx = 3.4.dp.toPx()
        val waveLen = 28.dp.toPx()

        // Subtle straight baseline track
        drawLine(
            color = trackColor.copy(alpha = 0.55f),
            start = androidx.compose.ui.geometry.Offset(strokePx, midY),
            end = androidx.compose.ui.geometry.Offset(size.width - strokePx, midY),
            strokeWidth = strokePx * 0.75f,
            cap = StrokeCap.Round,
        )

        val path = Path()
        val stepPx = 3f
        var x = strokePx
        var first = true
        while (x <= size.width - strokePx) {
            val y = midY + ampPx * sin((x / waveLen) * (2.0 * PI).toFloat() - phase)
            if (first) {
                path.moveTo(x, y)
                first = false
            } else {
                path.lineTo(x, y)
            }
            x += stepPx
        }
        drawPath(
            path = path,
            color = color,
            style = Stroke(width = strokePx, cap = StrokeCap.Round),
        )
    }
}

/**
 * Signature Material 3 Expressive Connected Button Group:
 * Outer ends are fully rounded (24dp), inner seams are crisp (6dp), and the
 * active segment spring-morphs into a full pill with primary emphasis.
 */
@Composable
fun <T> ExpressiveConnectedGroup(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        options.forEachIndexed { index, (value, label) ->
            val isSelected = value == selected
            val isFirst = index == 0
            val isLast = index == options.lastIndex

            val springSpec = spring<Dp>(
                dampingRatio = 0.62f,
                stiffness = Spring.StiffnessMedium,
            )
            val topStart by animateDpAsState(
                targetValue = if (isSelected || isFirst) 24.dp else 6.dp,
                animationSpec = springSpec,
                label = "ts",
            )
            val bottomStart by animateDpAsState(
                targetValue = if (isSelected || isFirst) 24.dp else 6.dp,
                animationSpec = springSpec,
                label = "bs",
            )
            val topEnd by animateDpAsState(
                targetValue = if (isSelected || isLast) 24.dp else 6.dp,
                animationSpec = springSpec,
                label = "te",
            )
            val bottomEnd by animateDpAsState(
                targetValue = if (isSelected || isLast) 24.dp else 6.dp,
                animationSpec = springSpec,
                label = "be",
            )

            val containerColor by animateColorAsState(
                targetValue = if (isSelected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                },
                animationSpec = tween(220),
                label = "bg",
            )
            val contentColor by animateColorAsState(
                targetValue = if (isSelected) {
                    MaterialTheme.colorScheme.onPrimary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                animationSpec = tween(220),
                label = "fg",
            )

            val shape = RoundedCornerShape(
                topStart = topStart,
                topEnd = topEnd,
                bottomStart = bottomStart,
                bottomEnd = bottomEnd,
            )

            Surface(
                modifier = Modifier
                    .weight(if (isSelected) 1.12f else 1f)
                    .height(42.dp)
                    .clip(shape)
                    .clickable { onSelect(value) },
                shape = shape,
                color = containerColor,
                contentColor = contentColor,
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 8.dp),
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/**
 * Computes Material 3 Expressive segmented list item corner shape:
 * outer edges 24dp, inner seams 6dp, and selected items pop out to 24dp all around.
 */
@Composable
fun segmentedItemShape(
    index: Int,
    count: Int,
    selected: Boolean = false,
): RoundedCornerShape {
    val springSpec = spring<Dp>(dampingRatio = 0.68f, stiffness = Spring.StiffnessMedium)
    val isFirst = index == 0
    val isLast = index == count - 1
    val top by animateDpAsState(
        targetValue = if (selected || isFirst) 24.dp else 6.dp,
        animationSpec = springSpec,
        label = "segTop",
    )
    val bottom by animateDpAsState(
        targetValue = if (selected || isLast) 24.dp else 6.dp,
        animationSpec = springSpec,
        label = "segBottom",
    )
    return RoundedCornerShape(topStart = top, topEnd = top, bottomStart = bottom, bottomEnd = bottom)
}

/** Material 3 Expressive section label above grouped containers. */
@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier.padding(start = 8.dp, bottom = 8.dp),
    )
}

/** A clean tonal container card on surfaceContainerLow with expressive 26dp corners. */
@Composable
fun SectionCard(
    modifier: Modifier = Modifier,
    title: String? = null,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier.fillMaxWidth()) {
        if (title != null) {
            SectionTitle(title)
        }
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = containerColor,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.padding(horizontal = 18.dp, vertical = 10.dp), content = content)
        }
    }
}

@Composable
fun SettingRow(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    trailing: @Composable (() -> Unit)? = null,
) {
    Row(
        modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            if (subtitle != null) {
                Spacer(Modifier.height(2.dp))
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (trailing != null) {
            Spacer(Modifier.width(14.dp))
            trailing()
        }
    }
}

/** Material 3 Expressive Switch with crisp checkmark icon inside the active thumb. */
@Composable
fun ExpressiveSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true,
) {
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        enabled = enabled,
        thumbContent = if (checked) {
            {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    modifier = Modifier.size(SwitchDefaults.IconSize),
                )
            }
        } else {
            null
        },
    )
}

@Composable
fun SwitchRow(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true,
) {
    SettingRow(title = title, subtitle = subtitle) {
        ExpressiveSwitch(checked = checked, onCheckedChange = onCheckedChange, enabled = enabled)
    }
}

@Composable
fun HDivider() {
    Box(
        Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
    )
}

@Composable
fun Pill(
    text: String,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.secondaryContainer,
    contentColor: Color = MaterialTheme.colorScheme.onSecondaryContainer,
) {
    Surface(
        shape = CircleShape,
        color = containerColor,
        contentColor = contentColor,
        modifier = modifier,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

/**
 * Current UTC offset of a zone, e.g. UTC+5:30. Returns an empty string when the
 * zone is unknown to the platform rather than lying with UTC+0.
 */
fun utcOffsetLabel(zoneId: String): String {
    val offset = runCatching { ZoneId.of(zoneId).rules.getOffset(Instant.now()) }.getOrNull()
        ?: return ""
    val minutes = offset.totalSeconds / 60
    val sign = if (minutes < 0) "-" else "+"
    val abs = kotlin.math.abs(minutes)
    val hours = abs / 60
    val rest = abs % 60
    return if (rest == 0) "UTC$sign$hours" else "UTC$sign$hours:%02d".format(rest)
}

private val CLOCK_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

/** Formats the live wall-clock HH:mm in [zoneId], or empty string if invalid. */
fun liveLocalTimeLabel(zoneId: String, now: Instant = Instant.now()): String =
    runCatching { ZonedDateTime.ofInstant(now, ZoneId.of(zoneId)).format(CLOCK_FMT) }
        .getOrDefault("")

/** Language currently used for strings, honouring a pinned app language. */
@Composable
fun appLanguage(): String =
    LocalConfiguration.current.locales[0].language.ifBlank { "en" }

/**
 * Opens system language settings with fallbacks for Chinese OEM ROMs
 * (vivo/OPPO/Xiaomi) that do not always resolve ACTION_LOCALE_SETTINGS.
 */
fun openSystemLanguageSettings(context: android.content.Context) {
    val candidates = listOf(
        android.content.Intent(android.provider.Settings.ACTION_LOCALE_SETTINGS),
        android.content.Intent("android.settings.LANGUAGE_SETTINGS"),
        android.content.Intent(android.provider.Settings.ACTION_SETTINGS),
    )
    for (intent in candidates) {
        intent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
        if (context.packageManager.resolveActivity(intent, 0) == null) continue
        if (runCatching { context.startActivity(intent) }.isSuccess) return
    }
}
