package app.hushpod.ui.component.model

import androidx.compose.animation.AnimatedContent
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledIconToggleButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.IconToggleButtonColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import app.hushpod.R
import app.hushpod.api.db.model.SystemLists
import app.hushpod.ui.component.ui.UiColors
import app.hushpod.ui.component.ui.UiIconButton
import app.hushpod.ui.helper.LocalDatabase
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ContentFavoriteButton(
    contentId: String,
    isPodcast: Boolean,
    /** A plain icon, for a row of icons without backgrounds. */
    plain: Boolean = false,
    /** The color of the plain icon. */
    tint: Color? = null,
    colors: IconToggleButtonColors = IconButtonDefaults.filledTonalIconToggleButtonColors()
) {
    val scope = rememberCoroutineScope()
    val db = LocalDatabase.current

    val isFavorite = db.listItems().isFavorite(contentId).collectAsState(false)

    val onToggle: () -> Unit = {
            scope.launch {
                if(isFavorite.value) {
                    val item = db.listItems().get(
                        listId = SystemLists.FAVORITES.id,
                        contentId = contentId
                    )

                    db.listItems().deleteAndReindex(
                        listId = item.listId,
                        itemId = item.id,
                        deletedPosition = item.position
                    )
                } else {
                    val position = db.listItems().getNextPosition(SystemLists.FAVORITES.id)
                        ?: 0

                    db.listItems().addListItemAndRefreshItemCount(
                        listId = SystemLists.FAVORITES.id,
                        contentId = contentId,
                        isPodcast = isPodcast,
                        position = position
                    )
                }
            }
    }

    if (plain) {
        UiIconButton(
            icon = if (isFavorite.value) Icons.Rounded.Star else Icons.Rounded.StarBorder,
            contentDescription = stringResource(
                if (isFavorite.value) R.string.common_action_remove_from_favorites
                else R.string.common_action_add_to_favorites
            ),
            onClick = onToggle,
            tint = tint ?: if (isFavorite.value) UiColors.accent else UiColors.icon
        )
        return
    }

    FilledIconToggleButton(
        checked = isFavorite.value,
        onCheckedChange = { onToggle() },
        colors = colors
    ) {
        AnimatedContent(
            transitionSpec = app.hushpod.ui.theme.AppMotion.contentSwap(),
            targetState = isFavorite.value
        ) { isFavorite ->
            when(isFavorite) {
                true -> {
                    Icon(
                        imageVector = Icons.Rounded.Star,
                        contentDescription = stringResource(R.string.common_action_remove_from_favorites)
                    )
                }

                false -> {
                    Icon(
                        imageVector = Icons.Rounded.StarBorder,
                        contentDescription = stringResource(R.string.common_action_add_to_favorites)
                    )
                }
            }
        }
    }
}