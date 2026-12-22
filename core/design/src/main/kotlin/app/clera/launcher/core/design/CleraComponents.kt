package app.clera.launcher.core.design

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.clera.launcher.core.model.AppInfo
import app.clera.launcher.core.model.VisualStyle

/**
 * Core container that adapts seamlessly between CLERA SOLID and GLASS visual modes
 * without altering layout geometry.
 */
@Composable
fun CleraSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    elevated: Boolean = false,
    borderColor: Color? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val colors = CleraTheme.colors
    val fillColor = if (elevated) colors.surfaceElevated else colors.surface
    val resolvedBorder = borderColor ?: colors.border
    val isGlass = colors.style == VisualStyle.GLASS

    Box(
        modifier = modifier
            .clip(shape)
            .background(
                if (isGlass) {
                    Brush.verticalGradient(
                        colors = listOf(
                            fillColor.copy(alpha = (fillColor.alpha + 0.08f).coerceAtMost(0.92f)),
                            fillColor,
                        ),
                    )
                } else {
                    SolidColor(fillColor)
                },
            )
            .border(
                border = BorderStroke(1.dp, resolvedBorder),
                shape = shape,
            ),
        content = content,
    )
}

/**
 * Reusable CLERA search bar shared across the app drawer and instant search overlay.
 */
@Composable
fun CleraSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    focusRequester: FocusRequester? = null,
    onSearch: (() -> Unit)? = null,
    trailingContent: (@Composable () -> Unit)? = null,
) {
    val colors = CleraTheme.colors
    val isActive = query.isNotEmpty()

    CleraSurface(
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp),
        shape = RoundedCornerShape(26.dp),
        elevated = true,
        borderColor = if (isActive) colors.borderStrong else colors.border,
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = "Search",
                    tint = if (isActive) colors.accent else colors.textSecondary,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (query.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textMuted,
                    )
                }
                val fieldModifier = Modifier
                    .fillMaxWidth()
                    .let { if (focusRequester != null) it.focusRequester(focusRequester) else it }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    modifier = fieldModifier,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        color = colors.textPrimary,
                        fontWeight = FontWeight.Medium,
                    ),
                    cursorBrush = SolidColor(colors.accent),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = { onSearch?.invoke() },
                    ),
                )
            }
            if (query.isNotEmpty()) {
                IconButton(
                    onClick = { onQueryChange("") },
                    modifier = Modifier.size(32.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Clear search",
                        tint = colors.textSecondary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            if (trailingContent != null) {
                trailingContent()
            }
        }
    }
}

/**
 * Renders an installed application's real icon bitmap loaded asynchronously from cache,
 * falling back to a crisp monochromatic monogram while loading or if unavailable.
 */
@Composable
fun CleraAppIcon(
    app: AppInfo,
    loadIcon: suspend (AppInfo, Int) -> Bitmap?,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    cornerRadius: Dp = 14.dp,
) {
    val colors = CleraTheme.colors
    var bitmap by remember(app.componentKey) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(app.componentKey) {
        bitmap = loadIcon(app, 144)
    }

    val shape = RoundedCornerShape(cornerRadius)
    val loaded = bitmap

    Box(
        modifier = modifier
            .size(size)
            .clip(shape),
        contentAlignment = Alignment.Center,
    ) {
        if (loaded != null) {
            Image(
                bitmap = loaded.asImageBitmap(),
                contentDescription = app.label,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.surfaceElevated)
                    .border(1.dp, colors.border, shape),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = app.firstLetter.toString(),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = colors.textSecondary,
                )
            }
        }
    }
}

/**
 * Subtle Nothing-inspired dot-matrix divider line reinforcing CLERA's graphic identity.
 */
@Composable
fun CleraDotMatrixDivider(
    modifier: Modifier = Modifier,
    highlightCenter: Boolean = false,
) {
    val colors = CleraTheme.colors
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(6.dp),
    ) {
        val spacing = 8.dp.toPx()
        val radius = 1.25.dp.toPx()
        val count = (size.width / spacing).toInt().coerceAtLeast(1)
        val centerIndex = count / 2
        val y = size.height / 2f
        val startX = (size.width - (count - 1) * spacing) / 2f

        for (i in 0 until count) {
            val isAccent = highlightCenter && i == centerIndex
            drawCircle(
                color = if (isAccent) colors.accent else colors.dotInactive,
                radius = if (isAccent) radius * 1.45f else radius,
                center = Offset(startX + i * spacing, y),
            )
        }
    }
}

/**
 * Small status indicator dot (Signal Red by default for active/alert states).
 */
@Composable
fun CleraDotIndicator(
    color: Color = CleraTheme.colors.accent,
    size: Dp = 6.dp,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(color),
    )
}

/**
 * Compact pill button/chip used for style toggles, quick actions, and status badges.
 */
@Composable
fun CleraChip(
    label: String,
    selected: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingDot: Boolean = false,
) {
    val colors = CleraTheme.colors
    val shape = RoundedCornerShape(50)
    val bgColor = when {
        selected -> colors.textPrimary
        colors.style == VisualStyle.GLASS -> colors.surface
        else -> colors.surfaceElevated
    }
    val fgColor = if (selected) {
        if (colors.isDark) CleraPalette.DeepBlack else CleraPalette.OffWhite
    } else {
        colors.textPrimary
    }

    Surface(
        modifier = modifier
            .clip(shape)
            .clickable(onClick = onClick),
        shape = shape,
        color = bgColor,
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) colors.textPrimary else colors.border,
        ),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (leadingDot) {
                CleraDotIndicator(
                    color = if (selected) colors.accent else colors.textMuted,
                    size = 6.dp,
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.9.sp,
                ),
                color = fgColor,
            )
        }
    }
}

/**
 * Minimal CLERA wordmark with its signature Signal Red dot.
 */
@Composable
fun CleraWordmark(
    modifier: Modifier = Modifier,
) {
    val colors = CleraTheme.colors
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "CLERA",
            style = MaterialTheme.typography.labelMedium.copy(
                letterSpacing = 3.2.sp,
                fontWeight = FontWeight.SemiBold,
            ),
            color = colors.textPrimary,
        )
        Spacer(modifier = Modifier.width(4.dp))
        CleraDotIndicator(color = colors.accent, size = 5.dp)
    }
}

/**
 * Simple clickable wrapper without heavy Material ripple clutter on minimal home canvas.
 */
@Composable
fun Modifier.cleraQuietClick(onClick: () -> Unit): Modifier =
    this.clickable(
        interactionSource = remember { MutableInteractionSource() },
        indication = null,
        onClick = onClick,
    )
