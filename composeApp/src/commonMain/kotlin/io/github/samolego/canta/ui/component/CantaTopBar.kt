package io.github.samolego.canta.ui.component

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.FilterAlt
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.Backdrop
import io.github.samolego.canta.APP_NAME
import io.github.samolego.canta.generated.resources.Res
import io.github.samolego.canta.generated.resources.back
import io.github.samolego.canta.generated.resources.clear_search
import io.github.samolego.canta.generated.resources.filter
import io.github.samolego.canta.generated.resources.more_options
import io.github.samolego.canta.generated.resources.search
import io.github.samolego.canta.generated.resources.search_apps
import io.github.samolego.canta.ui.menu.FiltersMenu
import io.github.samolego.canta.ui.menu.MoreOptionsMenu
import io.github.samolego.canta.ui.viewmodel.AppListViewModel
import org.jetbrains.compose.resources.stringResource

/**
 * Floating translucent Liquid Glass top bar with a clean title pill, action icon
 * capsule, smooth search expansion, and live predictive-back collapse.
 */
@Composable
fun CantaTopBar(
    openBadgesInfoDialog: () -> Unit,
    navigateToPage: (route: String) -> Unit,
    appListViewModel: AppListViewModel,
    backdrop: Backdrop? = null,
    liquidGlassEnabled: Boolean = true,
) {
    var showMoreOptionsMenu by remember { mutableStateOf(false) }
    var showFiltersMenu by remember { mutableStateOf(false) }
    var searchActive by remember { mutableStateOf(false) }
    var searchBackProgress by remember { mutableFloatStateOf(0f) }
    var searchBackEdge by remember { mutableIntStateOf(0) }
    val searchFocusRequester = remember { FocusRequester() }
    val capsuleShape = RoundedCornerShape(percent = 50)

    PlatformPredictiveBackHandler(
        enabled = searchActive,
        onProgress = { progress, edge ->
            searchBackProgress = progress
            searchBackEdge = edge
        },
        onCancel = {
            searchBackProgress = 0f
        },
        onBack = {
            searchBackProgress = 0f
            searchActive = false
            appListViewModel.searchQuery = ""
        },
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        AnimatedContent(
            targetState = searchActive,
            transitionSpec = {
                (fadeIn(tween(220, easing = FastOutSlowInEasing)) +
                    scaleIn(tween(220, easing = FastOutSlowInEasing), initialScale = 0.96f)) togetherWith
                    (fadeOut(tween(160, easing = FastOutSlowInEasing)) +
                        scaleOut(tween(160, easing = FastOutSlowInEasing), targetScale = 0.96f))
            },
            label = "topBarSearchTransition",
        ) { isSearching ->
            if (!isSearching) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .height(48.dp)
                            .liquidGlassSurface(
                                backdrop = backdrop,
                                enabled = liquidGlassEnabled,
                                shape = capsuleShape,
                            )
                            .padding(horizontal = 20.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = APP_NAME,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }

                    Row(
                        modifier = Modifier
                            .height(48.dp)
                            .liquidGlassSurface(
                                backdrop = backdrop,
                                enabled = liquidGlassEnabled,
                                shape = capsuleShape,
                            )
                            .padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconClickButton(
                            onClick = { searchActive = true },
                            icon = Icons.Default.Search,
                            contentDescription = stringResource(Res.string.search),
                        )

                        Box {
                            IconClickButton(
                                onClick = { showFiltersMenu = !showFiltersMenu },
                                icon = Icons.Default.FilterAlt,
                                contentDescription = stringResource(Res.string.filter),
                            )
                            FiltersMenu(
                                showMenu = showFiltersMenu,
                                onDismiss = { showFiltersMenu = false },
                                appListViewModel = appListViewModel,
                            )
                        }

                        Box {
                            IconClickButton(
                                onClick = { showMoreOptionsMenu = !showMoreOptionsMenu },
                                icon = Icons.Default.MoreVert,
                                contentDescription = stringResource(Res.string.more_options),
                            )
                            MoreOptionsMenu(
                                showMenu = showMoreOptionsMenu,
                                showBadgeInfoDialog = openBadgesInfoDialog,
                                navigateToPage = navigateToPage,
                                onDismiss = { showMoreOptionsMenu = false },
                            )
                        }
                    }
                }
            } else {
                val direction = if (searchBackEdge == 0) 1f else -1f
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .graphicsLayer {
                            val scale = 1f - 0.06f * searchBackProgress
                            scaleX = scale
                            scaleY = scale
                            alpha = 1f - 0.35f * searchBackProgress
                            translationX = direction * 18.dp.toPx() * searchBackProgress
                        }
                        .liquidGlassSurface(
                            backdrop = backdrop,
                            enabled = liquidGlassEnabled,
                            shape = capsuleShape,
                        )
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconClickButton(
                        onClick = {
                            searchActive = false
                            appListViewModel.searchQuery = ""
                        },
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(Res.string.back),
                    )

                    TextField(
                        modifier = Modifier
                            .weight(1f)
                            .focusRequester(searchFocusRequester),
                        value = appListViewModel.searchQuery,
                        onValueChange = { appListViewModel.searchQuery = it },
                        placeholder = { Text(stringResource(Res.string.search_apps)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = {}),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent,
                            disabledIndicatorColor = Color.Transparent,
                            errorIndicatorColor = Color.Transparent,
                        ),
                    )

                    IconClickButton(
                        onClick = {
                            if (appListViewModel.searchQuery.isNotEmpty()) {
                                appListViewModel.searchQuery = ""
                            } else {
                                searchActive = false
                            }
                        },
                        icon = Icons.Default.Clear,
                        contentDescription = stringResource(Res.string.clear_search),
                    )
                }

                LaunchedEffect(Unit) {
                    searchFocusRequester.requestFocus()
                }
            }
        }
    }
}
