package app.hushpod.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ShortNavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteDefaults
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteItem
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffoldDefaults
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffoldState
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffoldValue
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteType
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavKey
import app.hushpod.ui.component.ui.UiColors
import app.hushpod.ui.helper.LocalSettingsRepository

@Composable
fun NavBarScaffold(
    layoutType: NavigationSuiteType = appNavigationSuiteType(),
    state: NavigationSuiteScaffoldState,

    currentNavKey: @Composable () -> NavKey,
    onClickItem: (item: NavBarItems) -> Unit,
    content: @Composable () -> Unit
) {
    val currentNavKey = currentNavKey()

    val settingsRepository = LocalSettingsRepository.current
    val scannerEnabled = settingsRepository.scanner.scannerEnabled
        .collectAsStateWithLifecycle(app.hushpod.SCANNER_ENABLED_DEFAULT)
    val bottomBarRaw = settingsRepository.appearance.bottomBarItemsRaw
        .collectAsStateWithLifecycle(NavBarItems.DEFAULT_RAW)
    val enabledItems = NavBarItems.parseList(bottomBarRaw.value)
        .filter { scannerEnabled.value || it != NavBarItems.SCANNER }

    // The selected tab shows only by its color (no pill).
    val barItemColors = ShortNavigationBarItemDefaults.colors(
        selectedIconColor = MaterialTheme.colorScheme.primary,
        selectedTextColorTopIconPosition = MaterialTheme.colorScheme.primary,
        selectedTextColorStartIconPosition = MaterialTheme.colorScheme.primary,
        selectedIndicatorColor = Color.Transparent,
        unselectedIconColor = UiColors.icon,
        unselectedTextColor = UiColors.icon
    )

    val barLabelSize = bottomBarLabelSize(enabledItems.map { stringResource(it.label) })

    NavigationSuiteScaffold(
        navigationSuiteType = layoutType,
        state = state,
        containerColor = Color.Transparent,
        navigationSuiteColors = NavigationSuiteDefaults.colors(
            shortNavigationBarContainerColor = UiColors.navigation
        ),
        navigationItems = {
            enabledItems.forEach {
                val selected = currentNavKey == it.navKey
                NavigationSuiteItem(
                    navigationSuiteType = layoutType,
                    icon = {
                        // D7: filled for the selected tab, outlined for the others.  The label
                        // already names the tab, so the icon itself is decorative.
                        Icon(
                            if (selected) it.icon else it.unselectedIcon,
                            contentDescription = null
                        )
                    },
                    label = {
                        Text(
                            text = stringResource(it.label),
                            fontSize = if (layoutType.isBottomBar()) barLabelSize else TextUnit.Unspecified,
                            maxLines = 1,
                            softWrap = false,
                            fontWeight = if (selected) FontWeight.Bold else null
                        )
                    },
                    selected = selected,
                    onClick = {
                        onClickItem(it)
                    },
                    colors = if (layoutType.isBottomBar()) barItemColors else null
                )
            }
        },
        content = {
            // R14: the bottom bar already handles the system navigation bar inset.  Consume it for
            // the screens inside, or their own Scaffolds add it again and leave a dark strip above
            // the bar (lists then can't scroll under the mini player).
            val consumeNavBarInset = layoutType.isBottomBar() &&
                state.currentValue == NavigationSuiteScaffoldValue.Visible
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        if (consumeNavBarInset) Modifier.consumeWindowInsets(WindowInsets.navigationBars)
                        else Modifier
                    ),
                propagateMinConstraints = true
            ) {
                content()
            }
        }
    )
}

/**
 * R15: M3 Expressive's layout choice: the short navigation bar on phones (wide, icon beside label,
 * in landscape) and the wide navigation rail on tablets and foldables.  One place, used by both
 * [NavBarScaffold] and Main.
 */
@Composable
fun appNavigationSuiteType(): NavigationSuiteType =
    NavigationSuiteScaffoldDefaults.navigationSuiteType(currentWindowAdaptiveInfo())

fun NavigationSuiteType.isBottomBar(): Boolean =
    this == NavigationSuiteType.ShortNavigationBarCompact ||
        this == NavigationSuiteType.ShortNavigationBarMedium ||
        this == NavigationSuiteType.NavigationBar

/** True when the bottom bar shows [item]. */
@Composable
fun isNavBarItemShown(item: NavBarItems): Boolean {
    val raw = LocalSettingsRepository.current.appearance.bottomBarItemsRaw
        .collectAsStateWithLifecycle(NavBarItems.DEFAULT_RAW)
    return item in NavBarItems.parseList(raw.value)
}

/** Six tabs leave little space. All labels get the size at which the longest one stays on one line. */
@Composable
private fun bottomBarLabelSize(labels: Collection<String>): TextUnit {
    val style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val barWidth = LocalWindowInfo.current.containerSize.width
    return remember(labels, style, measurer, density, barWidth) {
        val widest = labels.maxOfOrNull { measurer.measure(it, style, softWrap = false).size.width } ?: 0
        val space = barWidth.toFloat() / labels.size.coerceAtLeast(1) - with(density) { 4.dp.toPx() }
        if (widest > space && space > 0f) style.fontSize * (space / widest) else style.fontSize
    }
}
