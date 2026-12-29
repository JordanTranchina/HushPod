package app.hushpod.ui.component.common

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.SearchBarState
import androidx.compose.material3.SearchBarValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextOverflow
import app.hushpod.R
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommonSearchInputField(
    enabled: Boolean,
    textFieldState: TextFieldState,
    searchBarState: SearchBarState,
    modifier: Modifier = Modifier,
    placeholder: String = stringResource(R.string.common_search),
    colors: TextFieldColors? = null,
    onSearch: (text: String) -> Unit
) {
    val scope = rememberCoroutineScope()

    val appBarWithSearchColors = SearchBarDefaults.appBarWithSearchColors(
        searchBarColors = SearchBarDefaults.containedColors(state = searchBarState)
    )

    SearchBarDefaults.InputField(
        modifier = modifier,
        enabled = enabled,
        textFieldState = textFieldState,
        searchBarState = searchBarState,
        colors = colors ?: appBarWithSearchColors.searchBarColors.inputFieldColors,
        onSearch = { onSearch(it) },
        placeholder = {
            Text(
                modifier = Modifier.clearAndSetSemantics {},
                text = placeholder,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        leadingIcon = {
            AnimatedContent(
                transitionSpec = app.hushpod.ui.theme.AppMotion.contentSwap(),
                targetState = searchBarState.currentValue
            ) {
                when(it) {
                    SearchBarValue.Expanded -> {
                        IconButton(
                            onClick = {
                                scope.launch {
                                    searchBarState.animateToCollapsed()
                                }
                            }
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.ArrowBack,
                                stringResource(R.string.common_action_back)
                            )
                        }
                    }

                    else -> {
                        Icon(Icons.Rounded.Search, stringResource(R.string.common_search))
                    }
                }
            }
        },
        trailingIcon = {
            if (textFieldState.text.isNotEmpty()) {
                IconButton(onClick = { textFieldState.clearText() }) {
                    Icon(
                        Icons.Rounded.Close,
                        contentDescription = "Clear"
                    )
                }
            }
        }
    )
}