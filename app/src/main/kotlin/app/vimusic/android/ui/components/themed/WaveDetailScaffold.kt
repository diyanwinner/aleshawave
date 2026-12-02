package app.vimusic.android.ui.components.themed

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import app.vimusic.android.LocalPlayerAwareWindowInsets
import app.vimusic.android.R
import app.vimusic.android.utils.semiBold
import app.vimusic.core.ui.LocalAppearance
import app.vimusic.core.ui.utils.isLandscape

/** Opt-in WAVE horizontal category navigation. Legacy landscape layout is retained. */
@Composable
internal fun WaveDetailScaffold(
    key: String,
    tabs: List<Pair<Int, Int>>,
    onBack: () -> Unit,
    tabIndex: Int,
    onTabChange: (Int) -> Unit,
    firstTabRequired: Boolean = false,
    content: @Composable (Int) -> Unit
) {
    if (isLandscape) {
        Scaffold(
            key = key,
            topIconButtonId = R.drawable.chevron_back,
            onTopIconButtonClick = onBack,
            tabIndex = tabIndex,
            onTabChange = onTabChange,
            tabColumnContent = {
                tabs.forEachIndexed { index, (title, icon) ->
                    tab(index, title, icon, canHide = !firstTabRequired || index != 0)
                }
            }
        ) { content(it) }
        return
    }

    val (palette, typography) = LocalAppearance.current
    val insets = LocalPlayerAwareWindowInsets.current
    val selectedIndex = tabIndex.coerceIn(tabs.indices)
    val tabState = rememberLazyListState(initialFirstVisibleItemIndex = selectedIndex)

    // Keep the selected category visible, including restored tab state.
    LaunchedEffect(selectedIndex) {
        if (tabState.layoutInfo.visibleItemsInfo.none {
                it.index == selectedIndex &&
                    it.offset >= tabState.layoutInfo.viewportStartOffset &&
                    it.offset + it.size <= tabState.layoutInfo.viewportEndOffset
            }) {
            tabState.animateScrollToItem(selectedIndex)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background0)
            .padding(insets.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal).asPaddingValues())
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = onBack, role = Role.Button),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(R.drawable.chevron_back),
                    contentDescription = null,
                    colorFilter = ColorFilter.tint(palette.textSecondary),
                    modifier = Modifier.size(22.dp)
                )
            }

            LazyRow(
                state = tabState,
                modifier = Modifier.weight(1f).selectableGroup(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                itemsIndexed(tabs) { index, (title, icon) ->
                    val selected = index == selectedIndex
                    val tint = if (selected) palette.accent else palette.textSecondary
                    Row(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (selected) palette.accent.copy(alpha = 0.14f) else palette.background1)
                            .selectable(selected = selected, role = Role.Tab, onClick = { onTabChange(index) })
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Image(
                            painter = painterResource(icon),
                            contentDescription = null,
                            colorFilter = ColorFilter.tint(tint),
                            modifier = Modifier.size(18.dp)
                        )
                        BasicText(
                            text = stringResource(title),
                            style = typography.xs.semiBold.copy(color = tint),
                            maxLines = 1
                        )
                    }
                }
            }
        }

        Box(Modifier.weight(1f).fillMaxWidth()) {
            CompositionLocalProvider(
                LocalPlayerAwareWindowInsets provides insets.only(WindowInsetsSides.Bottom)
            ) {
                content(selectedIndex)
            }
        }
    }
}
