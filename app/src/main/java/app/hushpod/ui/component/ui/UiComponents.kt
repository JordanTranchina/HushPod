package app.hushpod.ui.component.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.hushpod.R
import app.hushpod.ui.dialog.ShimmerAsyncImage
import kotlinx.coroutines.launch

/** The line between rows. */
@Composable
fun UiSeparator(modifier: Modifier = Modifier) {
    HorizontalDivider(modifier = modifier, thickness = 1.dp, color = UiColors.border)
}

enum class UiIconButtonVariant {
    /** A plain icon in the accent color, for top bars. */
    Accent,

    /** A plain gray icon, for actions inside a page. */
    Muted,

    /** A white icon on a see-through dark circle, for use on artwork. */
    Overlay
}

@Composable
fun UiIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: UiIconButtonVariant = UiIconButtonVariant.Accent,
    enabled: Boolean = true,
    /** Replaces the color of the variant, for example with the color of the artwork. */
    tint: Color = when (variant) {
        UiIconButtonVariant.Accent -> UiColors.accent
        UiIconButtonVariant.Muted -> UiColors.icon
        UiIconButtonVariant.Overlay -> Color.White
    }
) {
    IconButton(modifier = modifier.size(48.dp), onClick = onClick, enabled = enabled) {
        Box(
            modifier = if (variant == UiIconButtonVariant.Overlay) {
                Modifier
                    .size(40.dp)
                    .background(Color.Black.copy(alpha = 0.4f), CircleShape)
            } else Modifier,
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (enabled) tint else tint.copy(alpha = 0.4f),
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

/** An icon with its name below it. [detail] is a smaller second line, for example a size. */
@Composable
fun UiLabeledAction(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = UiColors.accent,
    labelColor: Color = UiColors.mutedForeground,
    detail: String? = null,
    /** 0 to 1 draws a ring around a smaller icon. */
    progress: Float? = null,
    /** With one line, a long label gets smaller letters. */
    labelLines: Int = 1,
    enabled: Boolean = true
) {
    val alpha = if (enabled) 1f else 0.4f
    Column(
        modifier = modifier
            .clip(UiRadius.control)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(Modifier.size(28.dp), contentAlignment = Alignment.Center) {
            if (progress != null) CircularProgressIndicator(
                progress = { progress },
                modifier = Modifier.size(28.dp),
                color = tint,
                trackColor = tint.copy(alpha = 0.25f),
                strokeWidth = 2.dp
            )
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint.copy(alpha = alpha),
                modifier = Modifier.size(if (progress != null) 16.dp else 26.dp)
            )
        }
        Spacer(Modifier.height(5.dp))
        Text(
            text = label,
            style = UiText.rowSubtitle,
            color = labelColor.copy(alpha = alpha),
            textAlign = TextAlign.Center,
            maxLines = labelLines,
            overflow = TextOverflow.Ellipsis,
            autoSize = if (labelLines == 1) TextAutoSize.StepBased(minFontSize = 10.sp, maxFontSize = 15.sp, stepSize = 0.5.sp) else null
        )
        if (detail != null) Text(
            text = detail,
            style = UiText.rowSubtitle,
            color = UiColors.mutedForeground.copy(alpha = alpha),
            textAlign = TextAlign.Center,
            maxLines = 1,
            autoSize = TextAutoSize.StepBased(minFontSize = 9.sp, maxFontSize = 13.sp, stepSize = 0.5.sp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UiTopBar(
    title: String,
    modifier: Modifier = Modifier,
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {}
) {
    TopAppBar(
        modifier = modifier,
        expandedHeight = 56.dp,
        title = {
            Text(
                text = title,
                style = UiText.screenTitle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.semantics { heading() }
            )
        },
        navigationIcon = navigationIcon,
        actions = actions,
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = UiColors.background,
            scrolledContainerColor = UiColors.background,
            titleContentColor = UiColors.foreground
        )
    )
}

/** Square cover art. */
@Composable
fun UiArtwork(
    model: Any?,
    size: Dp,
    modifier: Modifier = Modifier,
    contentDescription: String? = null
) {
    ShimmerAsyncImage(
        modifier = modifier
            .size(size)
            .clip(UiRadius.artwork)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
        model = model,
        contentDescription = contentDescription,
        contentScale = ContentScale.Crop,
        targetSizePx = 192
    )
}

/** The cover of a playlist: one cover, a 2 by 2 mosaic, or an icon when it has no covers. */
@Composable
fun UiArtworkMosaic(
    images: List<String>,
    icon: ImageVector,
    size: Dp,
    modifier: Modifier = Modifier
) {
    val covers = remember(images) { images.filter { it.isNotBlank() }.distinct() }
    when {
        covers.isEmpty() -> Box(
            modifier = modifier
                .size(size)
                .clip(UiRadius.artwork)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = UiColors.icon, modifier = Modifier.size(size * 0.4f))
        }
        covers.size < 4 -> UiArtwork(model = covers.first(), size = size, modifier = modifier)
        else -> Column(modifier.size(size).clip(UiRadius.artwork)) {
            covers.take(4).chunked(2).forEach { pair ->
                Row {
                    pair.forEach { url ->
                        ShimmerAsyncImage(
                            modifier = Modifier.size(size / 2),
                            model = url,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            targetSizePx = 96
                        )
                    }
                }
            }
        }
    }
}

/** One line of a list: artwork, title and subtitle, and something at the end. */
@Composable
fun UiListRow(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    titleStyle: TextStyle = UiText.rowTitle,
    minHeight: Dp = 80.dp,
    horizontalPadding: Dp = UiSpacing.screen,
    contentSpacing: Dp = 16.dp,
    onLongClick: (() -> Unit)? = null,
    onLongClickLabel: String? = null,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .combinedClickable(
                role = Role.Button,
                onLongClickLabel = onLongClickLabel,
                onLongClick = onLongClick,
                onClick = onClick
            )
            .heightIn(min = minHeight)
            .padding(horizontal = horizontalPadding, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (leading != null) {
            leading()
            Spacer(Modifier.width(contentSpacing))
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = title,
                style = titleStyle,
                color = UiColors.foreground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = UiText.rowSubtitle,
                    color = UiColors.mutedForeground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (trailing != null) {
            Spacer(Modifier.width(12.dp))
            trailing()
        }
    }
}

/** The three lines of an episode in a list: a small line in capitals, the title, and the details. */
@Composable
fun UiEpisodeText(
    overline: String,
    title: String,
    details: String,
    modifier: Modifier = Modifier,
    muted: Color = UiColors.mutedForeground,
    detailsColor: Color = muted,
    detailsMaxLines: Int = 1,
    /** Shows before the details, for example the downloaded mark. */
    detailsIcon: (@Composable () -> Unit)? = null
) {
    val locale = androidx.compose.ui.platform.LocalLocale.current.platformLocale
    Column(modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = remember(overline, locale) { overline.uppercase(locale) },
            style = UiText.overline,
            color = muted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = title,
            style = UiText.rowTitle,
            color = UiColors.foreground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            detailsIcon?.invoke()
            Text(
                text = details,
                style = UiText.rowSubtitle.copy(fontSize = 14.sp, lineHeight = 18.sp),
                color = detailsColor,
                maxLines = detailsMaxLines,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/** A card whose lighter part, from the start, shows the progress (0 to 1). */
@Composable
fun Modifier.uiProgressCard(progress: () -> Float): Modifier {
    val done = UiColors.foreground.copy(alpha = 0.2f)
    val rest = UiColors.foreground.copy(alpha = 0.1f)
    return this
        .clip(UiRadius.control)
        .drawBehind {
            drawRect(rest)
            val width = size.width * progress().coerceIn(0f, 1f)
            val left = if (layoutDirection == LayoutDirection.Rtl) size.width - width else 0f
            drawRect(done, topLeft = Offset(left, 0f), size = Size(width, size.height))
        }
}

/** What a list screen shows when it has no rows. */
@Composable
fun UiEmptyState(icon: ImageVector, title: String, text: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp, vertical = 64.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(40.dp), tint = UiColors.icon)
        Spacer(Modifier.height(16.dp))
        Text(title, style = UiText.menu, color = UiColors.foreground, textAlign = TextAlign.Center)
        Spacer(Modifier.height(6.dp))
        Text(text, style = UiText.rowSubtitle, color = UiColors.mutedForeground, textAlign = TextAlign.Center)
    }
}

/** Tabs drawn as text, with a filled pill behind the selected one. */
@Composable
fun UiTabs(
    labels: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .selectableGroup()
            .padding(horizontal = UiSpacing.screen),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        labels.forEachIndexed { index, label ->
            val selected = index == selectedIndex
            Box(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .selectable(selected = selected, role = Role.Tab, onClick = { onSelect(index) }),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    style = UiText.label,
                    color = if (selected) UiColors.page else UiColors.mutedForeground,
                    maxLines = 1,
                    modifier = Modifier
                        .background(
                            color = if (selected) UiColors.foreground else Color.Transparent,
                            shape = UiRadius.control
                        )
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }
    }
}

/** An outlined pill, for categories. */
@Composable
fun UiChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    trailingIcon: ImageVector? = null
) {
    Surface(
        modifier = modifier.semantics { this.selected = selected },
        onClick = onClick,
        shape = CircleShape,
        color = if (selected) UiColors.foreground else Color.Transparent,
        contentColor = if (selected) UiColors.background else UiColors.foreground,
        border = if (selected) null else BorderStroke(1.dp, UiColors.icon.copy(alpha = 0.7f))
    ) {
        Row(
            modifier = Modifier
                .height(40.dp)
                .padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(label, style = UiText.label.copy(letterSpacing = 0.sp), maxLines = 1)
            if (trailingIcon != null) {
                Icon(trailingIcon, contentDescription = null, modifier = Modifier.size(20.dp))
            }
        }
    }
}

/** A search field. */
@Composable
fun UiSearchInput(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    onSearch: () -> Unit = {}
) {
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        textStyle = UiText.rowTitle.copy(color = UiColors.foreground),
        cursorBrush = SolidColor(UiColors.accent),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { onSearch() }),
        modifier = modifier,
        decorationBox = { field ->
            Row(
                modifier = Modifier
                    .heightIn(min = 40.dp)
                    .background(UiColors.input, UiRadius.control)
                    .padding(start = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Rounded.Search,
                    contentDescription = null,
                    tint = UiColors.icon,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(Modifier.width(10.dp))
                Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (value.isEmpty()) {
                        Text(
                            text = placeholder,
                            style = UiText.rowTitle,
                            color = UiColors.mutedForeground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    field()
                }
                if (value.isNotEmpty()) {
                    IconButton(onClick = { onValueChange("") }, modifier = Modifier.size(40.dp)) {
                        Icon(
                            Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.common_action_clear_search),
                            tint = UiColors.icon,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    )
}

/** One action of a [UiMenuSheet]. [value] shows the current choice at the end of the row. */
data class UiMenuItem(
    val icon: ImageVector,
    val label: String,
    val value: String? = null,
    val destructive: Boolean = false,
    /** False for a choice that the user may want to change again, such as a switch. */
    val closesSheet: Boolean = true,
    val onClick: () -> Unit
)

/** Actions in a sheet from the bottom of the screen. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UiMenuSheet(
    items: List<UiMenuItem>,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp),
        containerColor = UiColors.background,
        dragHandle = null
    ) {
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
        ) {
            items.forEachIndexed { index, item ->
                if (index > 0) UiSeparator()
                val color = if (item.destructive) MaterialTheme.colorScheme.error else UiColors.foreground
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .combinedClickable(role = Role.Button) {
                            if (item.closesSheet) {
                                scope.launch { sheetState.hide() }.invokeOnCompletion {
                                    onDismiss()
                                    item.onClick()
                                }
                            } else {
                                item.onClick()
                            }
                        }
                        .heightIn(min = 68.dp)
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        item.icon,
                        contentDescription = null,
                        tint = if (item.destructive) color else UiColors.accent,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(Modifier.width(20.dp))
                    Text(item.label, style = UiText.menu, color = color, modifier = Modifier.weight(1f))
                    if (item.value != null) {
                        Spacer(Modifier.width(12.dp))
                        Text(item.value, style = UiText.menu.copy(fontSize = 16.sp), color = UiColors.mutedForeground)
                    }
                }
            }
        }
    }
}

/** The number of episodes in Up Next, with the list mark behind it. */
@Composable
fun UiQueueCount(
    count: Int,
    contentDescription: String,
    modifier: Modifier = Modifier,
    suffix: String = "",
    foreground: Color = LocalContentColor.current,
    background: Color = UiColors.background
) {
    Row(
        modifier = modifier.semantics(mergeDescendants = true) {
            this.contentDescription = contentDescription
        },
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (count <= 0) {
            Icon(UiIcons.UpNext, contentDescription = null, tint = foreground, modifier = Modifier.size(24.dp))
        } else {
            Box(
                modifier = Modifier
                    .widthIn(min = 26.dp)
                    .height(20.dp)
                    .background(foreground, CircleShape)
                    .padding(horizontal = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (count > 999) "999+" else "$count$suffix",
                    style = UiText.overline.copy(
                        fontSize = 13.sp,
                        lineHeight = 16.sp,
                        letterSpacing = 0.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = background,
                    maxLines = 1
                )
            }
            Column(
                modifier = Modifier.padding(start = 2.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                repeat(3) {
                    Box(
                        Modifier
                            .size(width = 9.dp, height = 2.dp)
                            .background(foreground.copy(alpha = 0.5f), CircleShape)
                    )
                }
            }
        }
    }
}

/** Skip back or forward, with the number of seconds inside the arrow. */
@Composable
fun UiSkipButton(
    seconds: Int,
    forward: Boolean,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconSize: Dp = 44.dp,
    tint: Color = LocalContentColor.current
) {
    IconButton(onClick = onClick, modifier = modifier.size(maxOf(iconSize + 12.dp, 48.dp))) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = if (forward) UiIcons.SkipForward else UiIcons.SkipBack,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(iconSize)
            )
            if (iconSize >= 32.dp) Text(
                text = seconds.toString(),
                // The number belongs to the icon, so it doesn't grow with the font size setting.
                style = UiText.overline.copy(
                    fontSize = with(androidx.compose.ui.platform.LocalDensity.current) { (iconSize * 0.3f).toSp() },
                    lineHeight = with(androidx.compose.ui.platform.LocalDensity.current) { (iconSize * 0.3f).toSp() },
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.sp
                ),
                color = tint,
                maxLines = 1,
                modifier = Modifier
                    .padding(top = iconSize * 0.16f)
                    .clearAndSetSemantics {}
            )
        }
    }
}

/** A number with its name below it. */
@Composable
fun UiStat(value: String, label: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.semantics(mergeDescendants = true) {},
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(value, style = UiText.menu.copy(fontWeight = FontWeight.Bold), color = UiColors.foreground)
        Text(
            label.uppercase(androidx.compose.ui.platform.LocalLocale.current.platformLocale),
            style = UiText.overline,
            color = UiColors.mutedForeground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
