package app.vimusic.android.ui.screens.artist

import android.content.Intent
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import app.vimusic.android.LocalPlayerAwareWindowInsets
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.vimusic.android.LocalAppContainer
import app.vimusic.android.LocalPlayerServiceBinder
import app.vimusic.android.R
import app.vimusic.android.models.Artist
import app.vimusic.android.preferences.UIStatePreferences
import app.vimusic.android.ui.components.LocalMenuState
import app.vimusic.android.ui.components.themed.Header
import app.vimusic.android.ui.components.themed.HeaderIconButton
import app.vimusic.android.ui.components.themed.HeaderPlaceholder
import app.vimusic.android.ui.components.themed.NonQueuedMediaItemMenu
import app.vimusic.android.ui.components.themed.RetryMessage
import app.vimusic.android.ui.components.themed.Scaffold
import app.vimusic.android.ui.components.themed.adaptiveThumbnailContent
import app.vimusic.android.ui.items.AlbumItem
import app.vimusic.android.ui.items.AlbumItemPlaceholder
import app.vimusic.android.ui.items.SongItem
import app.vimusic.android.ui.items.SongItemPlaceholder
import app.vimusic.android.ui.items.VideoItem
import app.vimusic.android.ui.items.VideoItemPlaceholder
import app.vimusic.android.ui.modifiers.songSwipeActions
import app.vimusic.android.ui.screens.GlobalRoutes
import app.vimusic.android.ui.screens.Route
import app.vimusic.android.ui.screens.albumRoute
import app.vimusic.android.ui.screens.searchresult.ItemsPage
import app.vimusic.android.ui.state.LoadState
import app.vimusic.android.ui.state.contentOrNull
import app.vimusic.android.ui.viewmodels.ArtistViewModel
import app.vimusic.android.utils.asMediaItem
import app.vimusic.android.utils.forcePlay
import app.vimusic.android.utils.semiBold
import app.vimusic.compose.persist.PersistMapCleanup
import app.vimusic.compose.persist.persist
import app.vimusic.compose.routing.RouteHandler
import app.vimusic.core.ui.Dimensions
import app.vimusic.core.ui.LocalAppearance
import app.vimusic.core.ui.utils.isLandscape
import app.vimusic.providers.youtubemusic.innertube.YoutubeMusicInnertube
import com.valentinilk.shimmer.shimmer

@OptIn(ExperimentalFoundationApi::class)
@Route
@Composable
fun ArtistScreen(browseId: String) {
    val viewModel: ArtistViewModel = viewModel(
        key = "artist:$browseId",
        factory = ArtistViewModel.factory(
            browseId = browseId,
            repository = LocalAppContainer.current.artistRepository
        )
    )
    val binder = LocalPlayerServiceBinder.current
    val menuState = LocalMenuState.current

    val saveableStateHolder = rememberSaveableStateHolder()

    PersistMapCleanup(prefix = "artist/$browseId/")

    var persistedArtist by persist<Artist?>("artist/$browseId/artist")

    var artistPage by persist<YoutubeMusicInnertube.ArtistPage?>("artist/$browseId/artistPage")
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val stateArtist = uiState.contentOrNull()?.artist
    val artist = stateArtist ?: persistedArtist
    val statePage = uiState.contentOrNull()?.page
    val displayedPage = statePage ?: artistPage

    LaunchedEffect(browseId) {
        viewModel.loadArtist(cachedPage = artistPage)
    }
    LaunchedEffect(uiState) {
        if (uiState is LoadState.Content) {
            artistPage = (uiState as LoadState.Content).value.page
            stateArtist?.let { persistedArtist = it }
        }
    }

    RouteHandler {
        GlobalRoutes()

        Content {
            val thumbnailContent = adaptiveThumbnailContent(
                isLoading = uiState is LoadState.Loading && displayedPage == null,
                url = displayedPage?.thumbnail?.url ?: artist?.thumbnailUrl,
                modifier = if (isLandscape) Modifier else Modifier.widthIn(max = 232.dp),
                shape = CircleShape
            )

            val headerContent: @Composable (textButton: (@Composable () -> Unit)?) -> Unit =
                { textButton ->
                    if (uiState is LoadState.Loading && artist == null) HeaderPlaceholder(modifier = Modifier.shimmer()) else {
                        val (colorPalette) = LocalAppearance.current
                        val context = LocalContext.current

                        Header(title = artist?.name ?: stringResource(R.string.unknown)) {
                            textButton?.invoke()

                            Spacer(modifier = Modifier.weight(1f))

                            HeaderIconButton(
                                icon = if (artist?.bookmarkedAt == null) R.drawable.bookmark_outline
                                else R.drawable.bookmark,
                                color = colorPalette.accent,
                                onClick = { viewModel.toggleBookmark(artist) }
                            )

                            HeaderIconButton(
                                icon = R.drawable.share_social,
                                color = colorPalette.text,
                                onClick = {
                                    val sendIntent = Intent().apply {
                                        action = Intent.ACTION_SEND
                                        type = "text/plain"
                                        putExtra(
                                            Intent.EXTRA_TEXT,
                                            "https://music.youtube.com/channel/$browseId"
                                        )
                                    }

                                    context.startActivity(Intent.createChooser(sendIntent, null))
                                }
                            )
                        }
                    }
                }

            WaveArtistScaffold(
                onBack = pop,
                tabIndex = UIStatePreferences.artistScreenTabIndex,
                onTabChange = { UIStatePreferences.artistScreenTabIndex = it }
            ) { currentTabIndex ->
                saveableStateHolder.SaveableStateProvider(key = currentTabIndex) {
                    if (uiState is LoadState.Error && displayedPage == null && currentTabIndex != 4) {
                        RetryMessage(
                            onRetry = { viewModel.loadArtist(force = true) },
                            modifier = Modifier
                                .fillMaxSize()
                                .wrapContentSize()
                        )
                    } else when (currentTabIndex) {
                        0 -> ArtistOverview(
                            youtubeArtistPage = displayedPage,
                            thumbnailContent = thumbnailContent,
                            headerContent = headerContent,
                            onAlbumClick = { albumRoute(it) },
                            onViewAllSongsClick = { UIStatePreferences.artistScreenTabIndex = 1 },
                            onViewAllAlbumsClick = { UIStatePreferences.artistScreenTabIndex = 2 },
                            onViewAllSinglesClick = { UIStatePreferences.artistScreenTabIndex = 3 }
                        )

                        1 -> ItemsPage(
                            tag = "artist/$browseId/songs",
                            header = headerContent,
                            provider = displayedPage?.let {
                                { continuation -> viewModel.songsPage(displayedPage, continuation) }
                            },
                            itemContent = { song ->
                                SongItem(
                                    song = song,
                                    thumbnailSize = Dimensions.thumbnails.song,
                                    modifier = Modifier
                                        .combinedClickable(
                                            onLongClick = {
                                                menuState.display {
                                                    NonQueuedMediaItemMenu(
                                                        onDismiss = menuState::hide,
                                                        mediaItem = song.asMediaItem
                                                    )
                                                }
                                            },
                                            onClick = {
                                                binder?.stopRadio()
                                                binder?.player?.forcePlay(song.asMediaItem)
                                                binder?.setupRadio(song.info?.endpoint)
                                            }
                                        )
                                        .songSwipeActions(
                                            key = "artist/$browseId/songs",
                                            mediaItem = song.asMediaItem
                                        )
                                )
                            },
                            itemPlaceholderContent = {
                                SongItemPlaceholder(thumbnailSize = Dimensions.thumbnails.song)
                            }
                        )

                        2 -> ItemsPage(
                            tag = "artist/$browseId/albums",
                            header = headerContent,
                            emptyItemsText = stringResource(R.string.artist_has_no_albums),
                            provider = displayedPage?.let {
                                { continuation -> viewModel.albumsPage(displayedPage, continuation) }
                            },
                            itemContent = { album ->
                                AlbumItem(
                                    album = album,
                                    thumbnailSize = Dimensions.thumbnails.album,
                                    modifier = Modifier.clickable(onClick = { albumRoute(album.key) })
                                )
                            },
                            itemPlaceholderContent = {
                                AlbumItemPlaceholder(thumbnailSize = Dimensions.thumbnails.album)
                            }
                        )

                        3 -> ItemsPage(
                            tag = "artist/$browseId/singles",
                            header = headerContent,
                            emptyItemsText = stringResource(R.string.artist_has_no_singles),
                            provider = displayedPage?.let {
                                { continuation -> viewModel.singlesPage(displayedPage, continuation) }
                            },
                            itemContent = { album ->
                                AlbumItem(
                                    album = album,
                                    thumbnailSize = Dimensions.thumbnails.album,
                                    modifier = Modifier.clickable(onClick = { albumRoute(album.key) })
                                )
                            },
                            itemPlaceholderContent = {
                                AlbumItemPlaceholder(thumbnailSize = Dimensions.thumbnails.album)
                            }
                        )

                        4 -> ItemsPage(
                            // v3 replaces the carousel's ten-item snapshot with its complete
                            // more-content playlist and continuation pages.
                            tag = "artist/$browseId/videos/v3",
                            header = headerContent,
                            provider = displayedPage?.let {
                                { continuation -> viewModel.videosPage(displayedPage, continuation) }
                            },
                            itemContent = { video ->
                                VideoItem(
                                    video = video,
                                    thumbnailWidth = Dimensions.thumbnails.videoWidth,
                                    thumbnailHeight = Dimensions.thumbnails.videoHeight,
                                    modifier = Modifier.combinedClickable(
                                        onLongClick = {
                                            menuState.display {
                                                NonQueuedMediaItemMenu(
                                                    onDismiss = menuState::hide,
                                                    mediaItem = video.asMediaItem
                                                )
                                            }
                                        },
                                        onClick = {
                                            binder?.stopRadio()
                                            binder?.player?.forcePlay(video.asMediaItem)
                                            binder?.setupRadio(video.info?.endpoint)
                                        }
                                    )
                                )
                            },
                            itemPlaceholderContent = {
                                VideoItemPlaceholder(
                                    thumbnailWidth = Dimensions.thumbnails.videoWidth,
                                    thumbnailHeight = Dimensions.thumbnails.videoHeight,
                                )
                            }
                        )

                        5 -> ArtistLocalSongs(
                            browseId = browseId,
                            headerContent = headerContent,
                            thumbnailContent = thumbnailContent
                        )
                    }
                }
            }
        }
    }
}


/** Portrait artist navigation follows WAVE's horizontal controls, without
 * changing the shared scaffold or the artist's saved tab/content state. */
@Composable
private fun WaveArtistScaffold(
    onBack: () -> Unit,
    tabIndex: Int,
    onTabChange: (Int) -> Unit,
    content: @Composable (Int) -> Unit
) {
    val tabs = listOf(
        R.string.overview to R.drawable.sparkles,
        R.string.songs to R.drawable.musical_notes,
        R.string.albums to R.drawable.disc,
        R.string.singles to R.drawable.disc,
        R.string.videos to R.drawable.film,
        R.string.library to R.drawable.library
    )
    if (isLandscape) {
        Scaffold(
            key = "artist",
            topIconButtonId = R.drawable.chevron_back,
            onTopIconButtonClick = onBack,
            tabIndex = tabIndex,
            onTabChange = onTabChange,
            tabColumnContent = {
                tabs.forEachIndexed { index, (title, icon) -> tab(index, title, icon) }
            }
        ) { content(it) }
        return
    }

    val (palette, typography) = LocalAppearance.current
    val insets = LocalPlayerAwareWindowInsets.current
    val selectedIndex = tabIndex.coerceIn(tabs.indices)
    val tabState = rememberLazyListState(initialFirstVisibleItemIndex = selectedIndex)

    // "View all" switches tabs programmatically; keep the selected chip visible.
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
