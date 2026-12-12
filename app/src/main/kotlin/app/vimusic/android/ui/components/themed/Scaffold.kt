package app.vimusic.android.ui.components.themed

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection.Companion.Down
import androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection.Companion.Up
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import app.vimusic.android.LocalPlayerAwareWindowInsets
import app.vimusic.android.R
import app.vimusic.android.preferences.UIStatePreferences
import app.vimusic.android.utils.semiBold
import app.vimusic.core.ui.LocalAppearance
import app.vimusic.core.ui.utils.isLandscape
import kotlinx.collections.immutable.toImmutableList

/** Shared nested navigation. Portrait uses a compact back row and horizontal tabs. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun Scaffold(
    key: String,
    topIconButtonId: Int,
    onTopIconButtonClick: () -> Unit,
    tabIndex: Int,
    onTabChange: (Int) -> Unit,
    tabColumnContent: TabsBuilder.() -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable AnimatedVisibilityScope.(Int) -> Unit
) {
    val palette = LocalAppearance.current.colorPalette
    var hiddenTabs by UIStatePreferences.mutableTabStateOf(key)

    if (isLandscape) {
        Row(modifier = modifier.background(palette.background0).fillMaxSize()) {
            NavigationRail(
                topIconButtonId = topIconButtonId,
                onTopIconButtonClick = onTopIconButtonClick,
                tabIndex = tabIndex,
                onTabIndexChange = onTabChange,
                hiddenTabs = hiddenTabs,
                setHiddenTabs = { hiddenTabs = it.toImmutableList() },
                content = tabColumnContent
            )
            ScaffoldContent(tabIndex, Modifier.weight(1f), content)
        }
        return
    }

    val typography = LocalAppearance.current.typography
    val tabs = TabsBuilder.rememberTabs(tabColumnContent)
    val insets = LocalPlayerAwareWindowInsets.current
    val visibleTabs = tabs.withIndex().filter { it.index == tabIndex || it.value.key !in hiddenTabs }
    val tabState = rememberLazyListState()
    var editing by remember { mutableStateOf(false) }
    val topIconDescription = androidx.compose.ui.res.stringResource(
        if (topIconButtonId == R.drawable.settings) R.string.wave_settings else R.string.wave_back
    )

    if (editing) TabVisibilityDialog(
        tabs = tabs,
        hiddenTabs = hiddenTabs,
        setHiddenTabs = { hiddenTabs = it.toImmutableList() },
        onDismiss = { editing = false }
    )

    LaunchedEffect(tabIndex, visibleTabs.map { it.value.key }) {
        if (tabs.size <= 1) return@LaunchedEffect
        val selectedPosition = visibleTabs.indexOfFirst { it.index == tabIndex }
        if (selectedPosition >= 0 && tabState.layoutInfo.visibleItemsInfo.none {
                it.index == selectedPosition &&
                    it.offset >= tabState.layoutInfo.viewportStartOffset &&
                    it.offset + it.size <= tabState.layoutInfo.viewportEndOffset
            }) tabState.animateScrollToItem(selectedPosition)
    }

    Column(
        modifier = modifier
            .background(palette.background0)
            .fillMaxSize()
            .padding(insets.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal).asPaddingValues())
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .combinedClickable(onClick = onTopIconButtonClick)
                    .semantics { role = Role.Button; contentDescription = topIconDescription },
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(topIconButtonId),
                    contentDescription = null,
                    colorFilter = ColorFilter.tint(palette.textSecondary),
                    modifier = Modifier.size(22.dp)
                )
            }

            if (tabs.size > 1) LazyRow(
                state = tabState,
                modifier = Modifier.weight(1f).selectableGroup(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items(visibleTabs, key = { it.value.key }) { indexedTab ->
                    val selectedTab = indexedTab.index == tabIndex
                    val tint = if (selectedTab) palette.accent else palette.textSecondary
                    Row(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (selectedTab) palette.accent.copy(alpha = 0.14f) else palette.background1)
                            .combinedClickable(
                                onClick = { onTabChange(indexedTab.index) },
                                onLongClick = { editing = true }
                            )
                            .semantics { role = Role.Tab; selected = selectedTab }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Image(
                            painter = painterResource(indexedTab.value.icon),
                            contentDescription = null,
                            colorFilter = ColorFilter.tint(tint),
                            modifier = Modifier.size(18.dp)
                        )
                        BasicText(
                            text = indexedTab.value.title(),
                            style = typography.xs.semiBold.copy(color = tint),
                            modifier = Modifier.widthIn(max = 220.dp),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        Box(Modifier.weight(1f).fillMaxWidth()) {
            CompositionLocalProvider(
                LocalPlayerAwareWindowInsets provides insets.only(WindowInsetsSides.Bottom),
                LocalHeaderHeight provides 96.dp
            ) {
                ScaffoldContent(tabIndex, Modifier.fillMaxSize(), content)
            }
        }
    }
}

@Composable
private fun ScaffoldContent(
    tabIndex: Int,
    modifier: Modifier,
    content: @Composable AnimatedVisibilityScope.(Int) -> Unit
) = AnimatedContent(
    targetState = tabIndex,
    modifier = modifier,
    transitionSpec = {
        val slideDirection = if (targetState > initialState) Up else Down
        val animationSpec = spring(
            dampingRatio = 0.9f,
            stiffness = Spring.StiffnessLow,
            visibilityThreshold = IntOffset.VisibilityThreshold
        )
        ContentTransform(
            targetContentEnter = slideIntoContainer(slideDirection, animationSpec),
            initialContentExit = slideOutOfContainer(slideDirection, animationSpec),
            sizeTransform = null
        )
    },
    content = content,
    label = ""
)
