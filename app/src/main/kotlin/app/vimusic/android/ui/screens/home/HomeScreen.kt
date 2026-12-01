package app.vimusic.android.ui.screens.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.vimusic.android.LocalPlayerAwareWindowInsets
import app.vimusic.android.utils.semiBold
import app.vimusic.core.ui.LocalAppearance
import app.vimusic.core.ui.utils.isLandscape
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import app.vimusic.android.R
import app.vimusic.android.models.toUiMood
import app.vimusic.android.preferences.UIStatePreferences
import app.vimusic.android.ui.components.themed.Scaffold
import app.vimusic.android.ui.screens.GlobalRoutes
import app.vimusic.android.ui.screens.Route
import app.vimusic.android.ui.screens.albumRoute
import app.vimusic.android.ui.screens.artistRoute
import app.vimusic.android.ui.screens.builtInPlaylistRoute
import app.vimusic.android.ui.screens.builtinplaylist.BuiltInPlaylistScreen
import app.vimusic.android.ui.screens.localPlaylistRoute
import app.vimusic.android.ui.screens.localplaylist.LocalPlaylistScreen
import app.vimusic.android.ui.screens.mood.MoodScreen
import app.vimusic.android.ui.screens.mood.MoreAlbumsScreen
import app.vimusic.android.ui.screens.mood.MoreMoodsScreen
import app.vimusic.android.ui.screens.moodRoute
import app.vimusic.android.ui.screens.playlistRoute
import app.vimusic.android.ui.screens.searchRoute
import app.vimusic.android.ui.screens.settingsRoute
import app.vimusic.compose.persist.PersistMapCleanup
import app.vimusic.compose.routing.Route0
import app.vimusic.compose.routing.RouteHandler

private val moreMoodsRoute = Route0("moreMoodsRoute")
private val moreAlbumsRoute = Route0("moreAlbumsRoute")

@Route
@Composable
fun HomeScreen() {
    val saveableStateHolder = rememberSaveableStateHolder()

    PersistMapCleanup("home/")

    RouteHandler {
        GlobalRoutes()

        localPlaylistRoute { playlistId ->
            LocalPlaylistScreen(playlistId = playlistId)
        }

        builtInPlaylistRoute { builtInPlaylist ->
            BuiltInPlaylistScreen(builtInPlaylist = builtInPlaylist)
        }

        moodRoute { mood ->
            MoodScreen(mood = mood)
        }

        moreMoodsRoute {
            MoreMoodsScreen()
        }

        moreAlbumsRoute {
            MoreAlbumsScreen()
        }

        Content {
            WaveHomeScaffold(
                tabIndex = UIStatePreferences.homeScreenTabIndex,
                onTabChange = { UIStatePreferences.homeScreenTabIndex = it },
                onSearchClick = { searchRoute("") },
                onSettingsClick = { settingsRoute() }
            ) { currentTabIndex ->
                saveableStateHolder.SaveableStateProvider(key = currentTabIndex) {
                    val onSearchClick = { searchRoute("") }
                    when (currentTabIndex) {
                        0 -> QuickPicks(
                            onAlbumClick = { albumRoute(it.key) },
                            onArtistClick = { artistRoute(it.key) },
                            onPlaylistClick = {
                                playlistRoute(
                                    p0 = it.key,
                                    p1 = null,
                                    p2 = null,
                                    p3 = it.channel?.name == "YouTube Music"
                                )
                            },
                            onSearchClick = onSearchClick
                        )

                        1 -> HomeDiscovery(
                            onMoodClick = { mood -> moodRoute(mood.toUiMood()) },
                            onNewReleaseAlbumClick = { albumRoute(it) },
                            onSearchClick = onSearchClick,
                            onMoreMoodsClick = { moreMoodsRoute() },
                            onMoreAlbumsClick = { moreAlbumsRoute() },
                            onPlaylistClick = { playlistRoute(it, null, null, true) }
                        )

                        2 -> HomeSongs(
                            onSearchClick = onSearchClick
                        )

                        3 -> HomePlaylists(
                            onBuiltInPlaylist = { builtInPlaylistRoute(it) },
                            onPlaylistClick = { localPlaylistRoute(it.id) },
                            onSearchClick = onSearchClick
                        )

                        4 -> HomeArtistList(
                            onArtistClick = { artistRoute(it.id) },
                            onSearchClick = onSearchClick
                        )

                        5 -> HomeAlbums(
                            onAlbumClick = { albumRoute(it.id) },
                            onSearchClick = onSearchClick
                        )

                        6 -> HomeLocalSongs(
                            onSearchClick = onSearchClick
                        )
                    }
                }
            }
        }
    }
}


@Composable
private fun WaveHomeScaffold(
    tabIndex: Int,
    onTabChange: (Int) -> Unit,
    onSearchClick: () -> Unit,
    onSettingsClick: () -> Unit,
    content: @Composable (Int) -> Unit
) {
    if (isLandscape) {
        Scaffold(
            key = "home",
            topIconButtonId = R.drawable.settings,
            onTopIconButtonClick = onSettingsClick,
            tabIndex = tabIndex,
            onTabChange = onTabChange,
            tabColumnContent = {
                tab(0, R.string.quick_picks, R.drawable.sparkles)
                tab(1, R.string.discover, R.drawable.globe)
                tab(2, R.string.songs, R.drawable.musical_notes)
                tab(3, R.string.playlists, R.drawable.playlist)
                tab(4, R.string.artists, R.drawable.person)
                tab(5, R.string.albums, R.drawable.disc)
                tab(6, R.string.local, R.drawable.download)
            }
        ) { content(it) }
        return
    }

    val (palette, typography) = LocalAppearance.current
    val insets = LocalPlayerAwareWindowInsets.current
    val libraryTabs = listOf(
        2 to R.string.songs,
        3 to R.string.playlists,
        4 to R.string.artists,
        5 to R.string.albums,
        6 to R.string.local
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background0)
            .padding(insets.only(WindowInsetsSides.Bottom).asPaddingValues())
    ) {
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            CompositionLocalProvider(
                LocalPlayerAwareWindowInsets provides insets.only(
                    WindowInsetsSides.Top + WindowInsetsSides.Horizontal
                )
            ) {
                content(tabIndex)
            }
        }

        if (tabIndex in 2..6) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.background0)
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                libraryTabs.forEach { (index, title) ->
                    val selected = tabIndex == index
                    BasicText(
                        text = stringResource(title),
                        style = typography.xs.semiBold.copy(
                            color = if (selected) palette.accent else palette.textSecondary
                        ),
                        modifier = Modifier
                            .clip(RoundedCornerShape(24.dp))
                            .background(if (selected) palette.accent.copy(alpha = 0.14f) else palette.background1)
                            .clickable { onTabChange(index) }
                            .padding(horizontal = 14.dp, vertical = 9.dp)
                    )
                }
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.background1)
                .padding(horizontal = 6.dp, vertical = 6.dp)
        ) {
            WaveNavItem("Home", R.drawable.sparkles, tabIndex == 0, { onTabChange(0) }, Modifier.weight(1f))
            WaveNavItem(stringResource(R.string.discover), R.drawable.globe, tabIndex == 1, { onTabChange(1) }, Modifier.weight(1f))
            WaveNavItem(stringResource(R.string.auto_search), R.drawable.search, false, onSearchClick, Modifier.weight(1f))
            WaveNavItem(stringResource(R.string.library), R.drawable.library, tabIndex in 2..6, { if (tabIndex !in 2..6) onTabChange(2) }, Modifier.weight(1f))
            WaveNavItem("Settings", R.drawable.settings, false, onSettingsClick, Modifier.weight(1f))
        }
    }
}

@Composable
private fun WaveNavItem(
    label: String,
    icon: Int,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val (palette, typography) = LocalAppearance.current
    val tint = if (selected) palette.accent else palette.textSecondary
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (selected) palette.accent.copy(alpha = 0.12f) else palette.background1)
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp)
    ) {
        Image(
            painter = painterResource(icon),
            contentDescription = null,
            colorFilter = ColorFilter.tint(tint),
            modifier = Modifier.size(22.dp)
        )
        BasicText(
            text = label,
            style = typography.xxs.semiBold.copy(color = tint),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
