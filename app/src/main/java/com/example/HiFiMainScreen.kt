package com.example

import android.content.ContentUris
import android.content.Context
import android.provider.MediaStore
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.SurroundSound
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.Waves
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.Player
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.ui.theme.AmberGold
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.HiFiBackground
import com.example.ui.theme.HiFiSurface
import com.example.ui.theme.HiFiSurfaceElevated
import com.example.ui.theme.HiFiSurfaceVariant
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.PlayerConstants
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.YouTubePlayer
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.listeners.AbstractYouTubePlayerListener
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.views.YouTubePlayerView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class MainTab {
    PLAYER,
    EXPLORE,
    DSP_STUDIO,
    LIBRARY
}

@Composable
fun HiFiMainScreen(
    onRequestPermission: () -> Unit,
    modifier: Modifier = Modifier
) {
    var currentTab by remember { mutableStateOf(MainTab.PLAYER) }
    val currentTrack by PlaybackService.currentTrack.collectAsState()
    val isPlaying by PlaybackService.isPlaying.collectAsState()
    val playbackPosition by PlaybackService.playbackPositionMs.collectAsState()
    val duration by PlaybackService.durationMs.collectAsState()
    val isShuffle by PlaybackService.isShuffle.collectAsState()
    val repeatMode by PlaybackService.repeatMode.collectAsState()
    val dspState by AudioDspManager.instance.dspState.collectAsState()

    val context = LocalContext.current
    var localTracks by remember { mutableStateOf<List<MusicTrack>>(emptyList()) }
    val coroutineScope = rememberCoroutineScope()

    // Global YouTube player bridge reference so controls work seamlessly across tabs
    var globalYouTubePlayer by remember { mutableStateOf<YouTubePlayer?>(null) }
    var isYouTubePlaying by remember { mutableStateOf(false) }

    fun scanLocalMusic() {
        onRequestPermission()
        coroutineScope.launch {
            val tracks = withContext(Dispatchers.IO) {
                queryLocalMusic(context)
            }
            localTracks = tracks
        }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("hifi_main_scaffold"),
        containerColor = HiFiBackground,
        bottomBar = {
            Column {
                if (currentTab != MainTab.PLAYER && currentTrack != null) {
                    MiniPlayerBar(
                        track = currentTrack!!,
                        isPlaying = if (currentTrack?.source == TrackSource.YOUTUBE) isYouTubePlaying else isPlaying,
                        onTogglePlay = {
                            if (currentTrack?.source == TrackSource.YOUTUBE) {
                                if (isYouTubePlaying) {
                                    globalYouTubePlayer?.pause()
                                } else {
                                    globalYouTubePlayer?.play()
                                }
                            } else {
                                PlaybackService.activeInstance?.togglePlayPause()
                            }
                        },
                        onTap = { currentTab = MainTab.PLAYER },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }

                NavigationBar(
                    containerColor = HiFiSurface,
                    tonalElevation = 8.dp,
                    modifier = Modifier.testTag("bottom_nav_bar")
                ) {
                    NavigationBarItem(
                        selected = currentTab == MainTab.PLAYER,
                        onClick = { currentTab = MainTab.PLAYER },
                        icon = { Icon(Icons.Default.GraphicEq, contentDescription = "Player") },
                        label = { Text("Player", fontSize = 11.sp) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = NeonCyan,
                            selectedTextColor = NeonCyan,
                            indicatorColor = HiFiSurfaceVariant,
                            unselectedIconColor = TextSecondary,
                            unselectedTextColor = TextSecondary
                        ),
                        modifier = Modifier.testTag("nav_item_player")
                    )
                    NavigationBarItem(
                        selected = currentTab == MainTab.EXPLORE,
                        onClick = { currentTab = MainTab.EXPLORE },
                        icon = { Icon(Icons.Default.Search, contentDescription = "Explore") },
                        label = { Text("Explore", fontSize = 11.sp) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = AmberGold,
                            selectedTextColor = AmberGold,
                            indicatorColor = HiFiSurfaceVariant,
                            unselectedIconColor = TextSecondary,
                            unselectedTextColor = TextSecondary
                        ),
                        modifier = Modifier.testTag("nav_item_explore")
                    )
                    NavigationBarItem(
                        selected = currentTab == MainTab.DSP_STUDIO,
                        onClick = { currentTab = MainTab.DSP_STUDIO },
                        icon = { Icon(Icons.Default.Tune, contentDescription = "DSP Studio") },
                        label = { Text("DSP Studio", fontSize = 11.sp) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = NeonMagenta,
                            selectedTextColor = NeonMagenta,
                            indicatorColor = HiFiSurfaceVariant,
                            unselectedIconColor = TextSecondary,
                            unselectedTextColor = TextSecondary
                        ),
                        modifier = Modifier.testTag("nav_item_dsp")
                    )
                    NavigationBarItem(
                        selected = currentTab == MainTab.LIBRARY,
                        onClick = { currentTab = MainTab.LIBRARY },
                        icon = { Icon(Icons.Default.LibraryMusic, contentDescription = "Library") },
                        label = { Text("Library", fontSize = 11.sp) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = EmeraldGreen,
                            selectedTextColor = EmeraldGreen,
                            indicatorColor = HiFiSurfaceVariant,
                            unselectedIconColor = TextSecondary,
                            unselectedTextColor = TextSecondary
                        ),
                        modifier = Modifier.testTag("nav_item_library")
                    )
                }
            }
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            when (currentTab) {
                MainTab.PLAYER -> {
                    PlayerTabContent(
                        track = currentTrack ?: MusicLibrary.FEATURED_YOUTUBE_TRACKS.first(),
                        isPlaying = isPlaying,
                        playbackPosition = playbackPosition,
                        duration = duration,
                        isShuffle = isShuffle,
                        repeatMode = repeatMode,
                        dspState = dspState,
                        onTogglePlay = { PlaybackService.activeInstance?.togglePlayPause() },
                        onNext = { PlaybackService.activeInstance?.playNextTrack() },
                        onPrevious = { PlaybackService.activeInstance?.playPreviousTrack() },
                        onSeek = { PlaybackService.activeInstance?.seekTo(it) },
                        onToggleShuffle = { PlaybackService.activeInstance?.toggleShuffle() },
                        onToggleRepeat = { PlaybackService.activeInstance?.toggleRepeatMode() },
                        onOpenDsp = { currentTab = MainTab.DSP_STUDIO },
                        onYouTubePlayerReady = { player -> globalYouTubePlayer = player },
                        onYouTubeStateChanged = { playing -> isYouTubePlaying = playing }
                    )
                }
                MainTab.EXPLORE -> {
                    ExploreTabContent(
                        onPlaySearchResult = { searchResult ->
                            val newTrack = MusicTrack(
                                id = "yt_${searchResult.videoId}",
                                title = searchResult.title,
                                artist = searchResult.channelName,
                                album = "YouTube Music",
                                mediaUri = "https://www.youtube.com/watch?v=${searchResult.videoId}",
                                thumbnailUrl = searchResult.thumbnailUrl,
                                source = TrackSource.YOUTUBE,
                                youtubeVideoId = searchResult.videoId,
                                audioFormat = "YouTube Hi-Res Audio",
                                bitRate = "384 kbps Opus"
                            )

                            // Pause local player if running
                            if (isPlaying) {
                                PlaybackService.activeInstance?.togglePlayPause()
                            }

                            PlaybackService.activeInstance?.playTrack(newTrack)
                            globalYouTubePlayer?.loadVideo(searchResult.videoId, 0f)
                            currentTab = MainTab.PLAYER
                        }
                    )
                }
                MainTab.DSP_STUDIO -> {
                    DspStudioTabContent(
                        dspState = dspState,
                        onMasterToggle = { AudioDspManager.instance.setMasterEnabled(it) },
                        onPresetSelect = { AudioDspManager.instance.applyPreset(it) },
                        onBandLevelChange = { band, level ->
                            AudioDspManager.instance.setBandLevel(band, level)
                        },
                        onBassBoostChange = { enabled, strength ->
                            AudioDspManager.instance.setBassBoost(enabled, strength)
                        },
                        onVirtualizerChange = { enabled, strength ->
                            AudioDspManager.instance.setVirtualizer(enabled, strength)
                        },
                        onLoudnessChange = { enabled, gain ->
                            AudioDspManager.instance.setLoudness(enabled, gain)
                        }
                    )
                }
                MainTab.LIBRARY -> {
                    LibraryTabContent(
                        featuredYouTubeTracks = MusicLibrary.FEATURED_YOUTUBE_TRACKS,
                        localTracks = localTracks,
                        currentTrack = currentTrack,
                        isPlaying = if (currentTrack?.source == TrackSource.YOUTUBE) isYouTubePlaying else isPlaying,
                        onSelectTrack = { track, list ->
                            if (track.source == TrackSource.YOUTUBE) {
                                if (isPlaying) PlaybackService.activeInstance?.togglePlayPause()
                                PlaybackService.activeInstance?.setQueue(list, list.indexOf(track))
                                track.youtubeVideoId?.let { globalYouTubePlayer?.loadVideo(it, 0f) }
                                currentTab = MainTab.PLAYER
                            } else {
                                globalYouTubePlayer?.pause()
                                PlaybackService.activeInstance?.setQueue(list, list.indexOf(track))
                                currentTab = MainTab.PLAYER
                            }
                        },
                        onScanLocal = { scanLocalMusic() }
                    )
                }
            }
        }
    }
}

/**
 * Tab Explore: Real-time search across YouTube Music
 */
@Composable
fun ExploreTabContent(
    onPlaySearchResult: (YouTubeSearchResult) -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var searchResults by remember { mutableStateOf<List<YouTubeSearchResult>>(emptyList()) }
    var isSearching by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()
    val keyboardController = LocalSoftwareKeyboardController.current

    val initialQueries = listOf("Lofi Girl", "Synthwave 80s", "Cyberpunk", "Chillhop", "Acoustic Guitar", "Sub Bass")

    fun performSearch(query: String) {
        if (query.isBlank()) return
        keyboardController?.hide()
        isSearching = true
        coroutineScope.launch {
            val results = YouTubeExtractionService.searchYouTube(query)
            searchResults = results
            isSearching = false
        }
    }

    LaunchedEffect(Unit) {
        if (searchResults.isEmpty()) {
            performSearch("Lofi Girl")
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(
            text = "Explore & Search",
            fontSize = 22.sp,
            fontWeight = FontWeight.Black,
            color = TextPrimary
        )
        Text(
            text = "Search and stream millions of YouTube songs in Hi-Fi quality",
            fontSize = 12.sp,
            color = TextSecondary
        )

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search songs, artists, or URLs...", fontSize = 13.sp, color = TextMuted) },
            leadingIcon = {
                Icon(Icons.Default.Search, contentDescription = "Search", tint = AmberGold)
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(Icons.Default.Clear, contentDescription = "Clear", tint = TextMuted)
                    }
                }
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { performSearch(searchQuery) }),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = AmberGold,
                unfocusedBorderColor = HiFiSurfaceVariant,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary,
                focusedContainerColor = HiFiSurface,
                unfocusedContainerColor = HiFiSurface
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("explore_search_field")
        )

        Spacer(modifier = Modifier.height(10.dp))

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(initialQueries) { tag ->
                FilterChip(
                    selected = searchQuery == tag,
                    onClick = {
                        searchQuery = tag
                        performSearch(tag)
                    },
                    label = { Text(tag, fontSize = 12.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = AmberGold,
                        selectedLabelColor = Color.Black,
                        containerColor = HiFiSurfaceVariant,
                        labelColor = TextPrimary
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (isSearching) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = AmberGold)
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Searching YouTube Music...",
                        fontSize = 13.sp,
                        color = TextSecondary
                    )
                }
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(searchResults) { result ->
                    YouTubeResultCard(
                        result = result,
                        onTap = { onPlaySearchResult(result) }
                    )
                }
            }
        }
    }
}

@Composable
fun YouTubeResultCard(
    result: YouTubeSearchResult,
    onTap: () -> Unit
) {
    Card(
        onClick = onTap,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = HiFiSurface),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("youtube_result_${result.videoId}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(width = 100.dp, height = 62.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.Black),
                contentAlignment = Alignment.BottomEnd
            ) {
                AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(result.thumbnailUrl)
                        .crossfade(true)
                        .build(),
                    contentDescription = result.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )

                if (result.durationText.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .padding(4.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color.Black.copy(alpha = 0.8f))
                            .padding(horizontal = 4.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = result.durationText,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = result.title,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.MusicNote,
                        contentDescription = null,
                        tint = AmberGold,
                        modifier = Modifier.size(12.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = result.channelName,
                        fontSize = 11.sp,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            IconButton(
                onClick = onTap,
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(HiFiSurfaceVariant)
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = "Play",
                    tint = AmberGold
                )
            }
        }
    }
}

/**
 * Tab Player:
 * Seamless dual-mode player supporting continuous YouTube playback in both
 * Audio-Only mode (Golden Visualizer) and 16:9 Video mode.
 */
@Composable
fun PlayerTabContent(
    track: MusicTrack,
    isPlaying: Boolean,
    playbackPosition: Long,
    duration: Long,
    isShuffle: Boolean,
    repeatMode: Int,
    dspState: DspState,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeek: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onToggleRepeat: () -> Unit,
    onOpenDsp: () -> Unit,
    onYouTubePlayerReady: (YouTubePlayer) -> Unit,
    onYouTubeStateChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var isVideoMode by remember { mutableStateOf(false) }
    var activeYouTubePlayer by remember { mutableStateOf<YouTubePlayer?>(null) }
    var isYtPlaying by remember { mutableStateOf(false) }
    var ytCurrentSecond by remember { mutableFloatStateOf(0f) }
    var ytDurationSecond by remember { mutableFloatStateOf(0f) }
    var lastLoadedVideoId by remember { mutableStateOf<String?>(null) }

    val lifecycleOwner = LocalLifecycleOwner.current

    val infiniteTransition = rememberInfiniteTransition(label = "vinyl_spin")
    val rotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rotation"
    )

    val currentPlaying = if (track.source == TrackSource.YOUTUBE) isYtPlaying else isPlaying

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // App Header & Mode Switcher
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "r-music",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Black,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (dspState.isMasterEnabled) NeonCyan.copy(alpha = 0.2f) else HiFiSurfaceVariant)
                            .border(1.dp, if (dspState.isMasterEnabled) NeonCyan else TextMuted, RoundedCornerShape(6.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = if (dspState.isMasterEnabled) "DSP Hi-Fi" else "BYPASS",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (dspState.isMasterEnabled) NeonCyan else TextMuted
                        )
                    }
                }
                Text(
                    text = if (isVideoMode) "16:9 YouTube Video Mode" else track.audioFormat,
                    fontSize = 11.sp,
                    color = if (isVideoMode) AmberGold else NeonCyan,
                    fontWeight = FontWeight.Medium
                )
            }

            if (track.source == TrackSource.YOUTUBE && track.youtubeVideoId != null) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(HiFiSurfaceVariant)
                        .padding(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (!isVideoMode) AmberGold else Color.Transparent)
                            .clickable { isVideoMode = false }
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Headphones,
                                contentDescription = "Audio Mode",
                                tint = if (!isVideoMode) Color.Black else TextSecondary,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Audio",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (!isVideoMode) Color.Black else TextSecondary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(4.dp))

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (isVideoMode) AmberGold else Color.Transparent)
                            .clickable { isVideoMode = true }
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Videocam,
                                contentDescription = "Video Mode",
                                tint = if (isVideoMode) Color.Black else TextSecondary,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Video",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isVideoMode) Color.Black else TextSecondary
                            )
                        }
                    }
                }
            } else {
                IconButton(
                    onClick = onOpenDsp,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(HiFiSurfaceVariant)
                ) {
                    Icon(Icons.Default.Tune, contentDescription = "DSP Settings", tint = NeonMagenta)
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Center Area: Dual Display (Video Mode 16:9 Frame OR Audio-Only High-Res Cover Art)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentAlignment = Alignment.Center
        ) {
            // YouTube Player View
            if (track.source == TrackSource.YOUTUBE && track.youtubeVideoId != null) {
                Box(
                    modifier = if (isVideoMode) {
                        Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .clip(RoundedCornerShape(16.dp))
                            .border(2.dp, AmberGold.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
                    } else {
                        // In Audio-Only mode, shrink to 1dp so audio continues playing without interruption
                        Modifier.size(1.dp)
                    }
                ) {
                    AndroidView(
                        factory = { context ->
                            YouTubePlayerView(context).apply {
                                enableAutomaticInitialization = false
                                initialize(object : AbstractYouTubePlayerListener() {
                                    override fun onReady(player: YouTubePlayer) {
                                        activeYouTubePlayer = player
                                        onYouTubePlayerReady(player)
                                        track.youtubeVideoId?.let {
                                            lastLoadedVideoId = it
                                            player.loadVideo(it, 0f)
                                        }
                                    }

                                    override fun onCurrentSecond(player: YouTubePlayer, second: Float) {
                                        ytCurrentSecond = second
                                    }

                                    override fun onVideoDuration(player: YouTubePlayer, duration: Float) {
                                        if (duration > 0f) {
                                            ytDurationSecond = duration
                                        }
                                    }

                                    override fun onStateChange(
                                        player: YouTubePlayer,
                                        state: PlayerConstants.PlayerState
                                    ) {
                                        val playing = (state == PlayerConstants.PlayerState.PLAYING)
                                        isYtPlaying = playing
                                        onYouTubeStateChanged(playing)
                                    }
                                })
                            }
                        },
                        update = { ytpView ->
                            if (lastLoadedVideoId != track.youtubeVideoId && track.youtubeVideoId != null) {
                                lastLoadedVideoId = track.youtubeVideoId
                                activeYouTubePlayer?.loadVideo(track.youtubeVideoId, 0f)
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            // Audio-Only Mode Artwork (Visible when NOT in Video Mode)
            if (!isVideoMode) {
                Box(
                    modifier = Modifier
                        .size(240.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                listOf(
                                    Color(track.coverGradientStart),
                                    Color(track.coverGradientEnd),
                                    HiFiSurface
                                )
                            )
                        )
                        .border(4.dp, Brush.sweepGradient(listOf(AmberGold, NeonCyan, NeonMagenta, AmberGold)), CircleShape)
                        .padding(10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (!track.thumbnailUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = ImageRequest.Builder(LocalContext.current)
                                .data(track.thumbnailUrl)
                                .crossfade(true)
                                .build(),
                            contentDescription = track.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .rotate(if (currentPlaying) rotation else 0f)
                                .clip(CircleShape)
                                .background(Color(0xFF0F111A))
                                .border(2.dp, Color(0xFF282C40), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(modifier = Modifier.size(160.dp).border(1.dp, Color(0xFF1E2235), CircleShape))
                            Box(modifier = Modifier.size(110.dp).border(1.dp, Color(0xFF1E2235), CircleShape))
                            Box(
                                modifier = Modifier
                                    .size(70.dp)
                                    .clip(CircleShape)
                                    .background(Brush.linearGradient(listOf(Color(track.coverGradientStart), Color(track.coverGradientEnd)))),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Headphones,
                                    contentDescription = "Playing",
                                    tint = TextPrimary,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Track Information
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = track.title,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "${track.artist} • ${track.album}",
                fontSize = 13.sp,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "${track.bitRate} • Hi-Res Master Studio",
                fontSize = 11.sp,
                color = AmberGold,
                fontWeight = FontWeight.SemiBold
            )
        }

        // Golden Audio Waveform Visualizer
        GoldenAudioVisualizer(
            isPlaying = currentPlaying,
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .padding(vertical = 4.dp)
        )

        // Progress Slider
        Column(modifier = Modifier.fillMaxWidth()) {
            val isYt = track.source == TrackSource.YOUTUBE
            val curPosMs = if (isYt) (ytCurrentSecond * 1000f).toLong() else playbackPosition
            val totalDurMs = if (isYt) {
                if (ytDurationSecond > 0f) (ytDurationSecond * 1000f).toLong() else 210_000L
            } else {
                if (duration > 0L) duration else 210_000L
            }

            val sliderRatio = (curPosMs.toFloat() / totalDurMs.toFloat()).coerceIn(0f, 1f)
            var isUserSeeking by remember { mutableStateOf(false) }
            var seekRatio by remember { mutableFloatStateOf(0f) }

            Slider(
                value = if (isUserSeeking) seekRatio else sliderRatio,
                onValueChange = {
                    isUserSeeking = true
                    seekRatio = it
                },
                onValueChangeFinished = {
                    isUserSeeking = false
                    val targetMs = (seekRatio * totalDurMs).toLong()
                    if (isYt) {
                        activeYouTubePlayer?.seekTo(targetMs / 1000f)
                    } else {
                        onSeek(targetMs)
                    }
                },
                colors = SliderDefaults.colors(
                    thumbColor = AmberGold,
                    activeTrackColor = AmberGold,
                    inactiveTrackColor = HiFiSurfaceVariant
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("track_progress_slider")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(text = formatMs(curPosMs), fontSize = 11.sp, color = TextSecondary)
                Text(text = formatMs(totalDurMs), fontSize = 11.sp, color = TextSecondary)
            }
        }

        // Controls Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onToggleShuffle,
                modifier = Modifier.testTag("shuffle_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Shuffle,
                    contentDescription = "Shuffle",
                    tint = if (isShuffle) NeonCyan else TextMuted
                )
            }

            IconButton(
                onClick = onPrevious,
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(HiFiSurfaceVariant)
                    .testTag("previous_button")
            ) {
                Icon(
                    imageVector = Icons.Default.SkipPrevious,
                    contentDescription = "Previous Track",
                    tint = TextPrimary,
                    modifier = Modifier.size(26.dp)
                )
            }

            Box(
                modifier = Modifier
                    .size(68.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(AmberGold, NeonCyan)))
                    .clickable {
                        if (track.source == TrackSource.YOUTUBE) {
                            if (isYtPlaying) {
                                activeYouTubePlayer?.pause()
                            } else {
                                activeYouTubePlayer?.play()
                            }
                        } else {
                            onTogglePlay()
                        }
                    }
                    .testTag("play_pause_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (currentPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = if (currentPlaying) "Pause" else "Play",
                    tint = Color.Black,
                    modifier = Modifier.size(36.dp)
                )
            }

            IconButton(
                onClick = onNext,
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(HiFiSurfaceVariant)
                    .testTag("next_button")
            ) {
                Icon(
                    imageVector = Icons.Default.SkipNext,
                    contentDescription = "Next Track",
                    tint = TextPrimary,
                    modifier = Modifier.size(26.dp)
                )
            }

            IconButton(
                onClick = onToggleRepeat,
                modifier = Modifier.testTag("repeat_button")
            ) {
                val repeatIcon = if (repeatMode == Player.REPEAT_MODE_ONE) Icons.Default.RepeatOne else Icons.Default.Repeat
                Icon(
                    imageVector = repeatIcon,
                    contentDescription = "Repeat",
                    tint = if (repeatMode != Player.REPEAT_MODE_OFF) NeonMagenta else TextMuted
                )
            }
        }

        // Quick DSP Shortcut Pill
        Card(
            onClick = onOpenDsp,
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = HiFiSurfaceVariant),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("quick_dsp_pill")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Waves,
                        contentDescription = null,
                        tint = AmberGold,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Preset: ${dspState.activePresetName} • Bass +${(dspState.bassBoostStrength / 10)}% • 3D Spatial ${(dspState.virtualizerStrength / 10)}%",
                        fontSize = 11.sp,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = Icons.Default.Tune,
                    contentDescription = "Open DSP",
                    tint = NeonMagenta,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
fun GoldenAudioVisualizer(
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val barCount = 28
    val infiniteTransition = rememberInfiniteTransition(label = "golden_wave_anim")

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (i in 0 until barCount) {
            val animDuration = 320 + (i % 8) * 80
            val targetHeight = if (isPlaying) 0.95f else 0.12f

            val heightFactor by infiniteTransition.animateFloat(
                initialValue = 0.12f,
                targetValue = targetHeight,
                animationSpec = infiniteRepeatable(
                    animation = tween(animDuration, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "gold_bar_$i"
            )

            val barHeight = if (isPlaying) (8.dp + (32.dp * heightFactor)) else 5.dp
            val barBrush = Brush.verticalGradient(
                listOf(
                    Color(0xFFFFDF00),
                    AmberGold,
                    Color(0xFFFF9900)
                )
            )

            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(barHeight)
                    .clip(RoundedCornerShape(2.dp))
                    .background(barBrush)
            )
        }
    }
}

@Composable
fun DspStudioTabContent(
    dspState: DspState,
    onMasterToggle: (Boolean) -> Unit,
    onPresetSelect: (String) -> Unit,
    onBandLevelChange: (Short, Short) -> Unit,
    onBassBoostChange: (Boolean, Int) -> Unit,
    onVirtualizerChange: (Boolean, Int) -> Unit,
    onLoudnessChange: (Boolean, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = HiFiSurface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Hi-Fi DSP Audio Engine",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        Text(
                            text = if (dspState.isMasterEnabled) "Active Hardware Processing" else "Bypass / Direct Sound",
                            fontSize = 12.sp,
                            color = if (dspState.isMasterEnabled) EmeraldGreen else TextMuted
                        )
                    }
                    Switch(
                        checked = dspState.isMasterEnabled,
                        onCheckedChange = onMasterToggle,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.Black,
                            checkedTrackColor = NeonCyan,
                            uncheckedThumbColor = TextMuted,
                            uncheckedTrackColor = HiFiSurfaceVariant
                        ),
                        modifier = Modifier.testTag("master_dsp_switch")
                    )
                }
            }
        }

        item {
            Text(
                text = "DSP Audiophile Profiles",
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextSecondary
            )
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(AudioDspManager.PRESETS) { preset ->
                    val isSelected = dspState.activePresetName == preset.name
                    FilterChip(
                        selected = isSelected,
                        onClick = { onPresetSelect(preset.name) },
                        label = { Text(preset.name, fontSize = 12.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = NeonCyan,
                            selectedLabelColor = Color.Black,
                            containerColor = HiFiSurfaceVariant,
                            labelColor = TextPrimary
                        )
                    )
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = HiFiSurface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Graphic Equalizer (5-Band)",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        Text(
                            text = "±15 dB",
                            fontSize = 12.sp,
                            color = NeonCyan,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    dspState.bands.forEach { band ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = band.displayFrequency,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TextPrimary,
                                modifier = Modifier.width(55.dp)
                            )

                            Slider(
                                value = band.currentLevelMb.toFloat(),
                                onValueChange = {
                                    onBandLevelChange(band.bandIndex, it.toInt().toShort())
                                },
                                valueRange = band.minLevelMb.toFloat()..band.maxLevelMb.toFloat(),
                                colors = SliderDefaults.colors(
                                    thumbColor = NeonCyan,
                                    activeTrackColor = NeonCyan,
                                    inactiveTrackColor = HiFiSurfaceVariant
                                ),
                                enabled = dspState.isMasterEnabled,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("eq_slider_${band.bandIndex}")
                            )

                            Text(
                                text = band.displayDb,
                                fontSize = 11.sp,
                                color = TextSecondary,
                                textAlign = TextAlign.End,
                                modifier = Modifier.width(50.dp)
                            )
                        }
                    }
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = HiFiSurface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Audiotrack, contentDescription = null, tint = NeonMagenta, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Deep Bass Boost", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                            }
                            Text("${(dspState.bassBoostStrength / 10)}%", fontSize = 13.sp, color = NeonMagenta, fontWeight = FontWeight.Bold)
                        }

                        Slider(
                            value = dspState.bassBoostStrength.toFloat(),
                            onValueChange = { onBassBoostChange(dspState.bassBoostEnabled, it.toInt()) },
                            valueRange = 0f..1000f,
                            colors = SliderDefaults.colors(
                                thumbColor = NeonMagenta,
                                activeTrackColor = NeonMagenta,
                                inactiveTrackColor = HiFiSurfaceVariant
                            ),
                            enabled = dspState.isMasterEnabled,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.SurroundSound, contentDescription = null, tint = ElectricBlue, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("3D Spatializer (Virtualizer)", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                            }
                            Text("${(dspState.virtualizerStrength / 10)}%", fontSize = 13.sp, color = ElectricBlue, fontWeight = FontWeight.Bold)
                        }

                        Slider(
                            value = dspState.virtualizerStrength.toFloat(),
                            onValueChange = { onVirtualizerChange(dspState.virtualizerEnabled, it.toInt()) },
                            valueRange = 0f..1000f,
                            colors = SliderDefaults.colors(
                                thumbColor = ElectricBlue,
                                activeTrackColor = ElectricBlue,
                                inactiveTrackColor = HiFiSurfaceVariant
                            ),
                            enabled = dspState.isMasterEnabled,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, tint = AmberGold, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Loudness Enhancer Preamp", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                            }
                            Text("+%.1f dB".format(dspState.loudnessGainMb / 100f), fontSize = 13.sp, color = AmberGold, fontWeight = FontWeight.Bold)
                        }

                        Slider(
                            value = dspState.loudnessGainMb.toFloat(),
                            onValueChange = { onLoudnessChange(dspState.loudnessEnabled, it.toInt()) },
                            valueRange = 0f..1200f,
                            colors = SliderDefaults.colors(
                                thumbColor = AmberGold,
                                activeTrackColor = AmberGold,
                                inactiveTrackColor = HiFiSurfaceVariant
                            ),
                            enabled = dspState.isMasterEnabled,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

/**
 * Tab Library:
 * Purely displays Featured YouTube Music and Device Local Music (No sound library)
 */
@Composable
fun LibraryTabContent(
    featuredYouTubeTracks: List<MusicTrack>,
    localTracks: List<MusicTrack>,
    currentTrack: MusicTrack?,
    isPlaying: Boolean,
    onSelectTrack: (MusicTrack, List<MusicTrack>) -> Unit,
    onScanLocal: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "Featured YouTube Music",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
            Text(
                text = "Trending YouTube Music streams in high fidelity",
                fontSize = 12.sp,
                color = TextSecondary
            )
        }

        items(featuredYouTubeTracks) { track ->
            val isCurrent = currentTrack?.id == track.id
            TrackListItem(
                track = track,
                isCurrent = isCurrent,
                isPlaying = isCurrent && isPlaying,
                onTap = { onSelectTrack(track, featuredYouTubeTracks) }
            )
        }

        item {
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Device Local Music",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Text(
                        text = "${localTracks.size} local tracks on device",
                        fontSize = 12.sp,
                        color = TextSecondary
                    )
                }

                Button(
                    onClick = onScanLocal,
                    colors = ButtonDefaults.buttonColors(containerColor = HiFiSurfaceVariant, contentColor = NeonCyan),
                    modifier = Modifier.testTag("scan_local_music_button")
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Scan Files", fontSize = 12.sp)
                }
            }
        }

        if (localTracks.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = HiFiSurface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Default.Folder, contentDescription = null, tint = TextMuted, modifier = Modifier.size(40.dp))
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("No local tracks loaded yet", fontSize = 14.sp, color = TextSecondary)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Tap 'Scan Files' to load MP3, FLAC, and WAV files from your device storage",
                            fontSize = 11.sp,
                            color = TextMuted,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            items(localTracks) { track ->
                val isCurrent = currentTrack?.id == track.id
                TrackListItem(
                    track = track,
                    isCurrent = isCurrent,
                    isPlaying = isCurrent && isPlaying,
                    onTap = { onSelectTrack(track, localTracks) }
                )
            }
        }
    }
}

@Composable
fun TrackListItem(
    track: MusicTrack,
    isCurrent: Boolean,
    isPlaying: Boolean,
    onTap: () -> Unit
) {
    Card(
        onClick = onTap,
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isCurrent) HiFiSurfaceElevated else HiFiSurface
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Brush.linearGradient(listOf(Color(track.coverGradientStart), Color(track.coverGradientEnd)))),
                contentAlignment = Alignment.Center
            ) {
                if (!track.thumbnailUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = ImageRequest.Builder(LocalContext.current)
                            .data(track.thumbnailUrl)
                            .crossfade(true)
                            .build(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = if (isPlaying) Icons.Default.GraphicEq else Icons.Default.MusicNote,
                        contentDescription = null,
                        tint = TextPrimary
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = track.title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isCurrent) NeonCyan else TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${track.artist} • ${track.album}",
                    fontSize = 12.sp,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = track.audioFormat,
                    fontSize = 10.sp,
                    color = AmberGold,
                    fontWeight = FontWeight.SemiBold
                )
                if (track.durationMs > 0) {
                    Text(
                        text = formatMs(track.durationMs),
                        fontSize = 11.sp,
                        color = TextMuted
                    )
                }
            }
        }
    }
}

@Composable
fun MiniPlayerBar(
    track: MusicTrack,
    isPlaying: Boolean,
    onTogglePlay: () -> Unit,
    onTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onTap,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = HiFiSurfaceElevated),
        modifier = modifier
            .border(1.dp, NeonCyan.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
            .testTag("mini_player_bar")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Brush.linearGradient(listOf(Color(track.coverGradientStart), Color(track.coverGradientEnd)))),
                    contentAlignment = Alignment.Center
                ) {
                    if (!track.thumbnailUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = ImageRequest.Builder(LocalContext.current)
                                .data(track.thumbnailUrl)
                                .crossfade(true)
                                .build(),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(
                            imageVector = if (isPlaying) Icons.Default.GraphicEq else Icons.Default.Headphones,
                            contentDescription = null,
                            tint = TextPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(10.dp))

                Column {
                    Text(
                        text = track.title,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = track.artist,
                        fontSize = 11.sp,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            IconButton(
                onClick = onTogglePlay,
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(AmberGold)
                    .testTag("mini_play_button")
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = if (isPlaying) "Pause" else "Play",
                    tint = Color.Black,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

fun formatMs(ms: Long): String {
    val totalSeconds = (ms / 1000).coerceAtLeast(0)
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return "%d:%02d".format(minutes, seconds)
}

fun extractYoutubeVideoId(input: String): String {
    val trimmed = input.trim()
    if (trimmed.length == 11 && !trimmed.contains("/") && !trimmed.contains("?") && !trimmed.contains("&") && !trimmed.contains("=")) {
        return trimmed
    }
    if (trimmed.contains("youtu.be/")) {
        val candidate = trimmed.substringAfter("youtu.be/").substringBefore("?").substringBefore("&").substringBefore("/")
        if (candidate.isNotEmpty()) return candidate
    }
    if (trimmed.contains("v=")) {
        val candidate = trimmed.substringAfter("v=").substringBefore("&").substringBefore("?")
        if (candidate.isNotEmpty()) return candidate
    }
    if (trimmed.contains("/embed/")) {
        val candidate = trimmed.substringAfter("/embed/").substringBefore("?").substringBefore("&").substringBefore("/")
        if (candidate.isNotEmpty()) return candidate
    }
    if (trimmed.contains("/shorts/")) {
        val candidate = trimmed.substringAfter("/shorts/").substringBefore("?").substringBefore("&").substringBefore("/")
        if (candidate.isNotEmpty()) return candidate
    }
    val lastSegment = trimmed.substringAfterLast("/").substringBefore("?").substringBefore("&")
    return if (lastSegment.length == 11) lastSegment else trimmed
}

fun queryLocalMusic(context: Context): List<MusicTrack> {
    val result = mutableListOf<MusicTrack>()
    val projection = arrayOf(
        MediaStore.Audio.Media._ID,
        MediaStore.Audio.Media.TITLE,
        MediaStore.Audio.Media.ARTIST,
        MediaStore.Audio.Media.ALBUM,
        MediaStore.Audio.Media.DURATION
    )
    val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0"

    try {
        context.contentResolver.query(
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
            projection,
            selection,
            null,
            "${MediaStore.Audio.Media.TITLE} ASC"
        )?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
            val durCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)

            while (cursor.moveToNext()) {
                val id = cursor.getLong(idCol)
                val title = cursor.getString(titleCol) ?: "Unknown Title"
                val artist = cursor.getString(artistCol) ?: "Unknown Artist"
                val album = cursor.getString(albumCol) ?: "Local Music"
                val duration = cursor.getLong(durCol)
                val contentUri = ContentUris.withAppendedId(
                    MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                    id
                )

                result.add(
                    MusicTrack(
                        id = "local_$id",
                        title = title,
                        artist = artist,
                        album = album,
                        durationMs = duration,
                        mediaUri = contentUri.toString(),
                        source = TrackSource.LOCAL,
                        audioFormat = "Local Lossless Master",
                        bitRate = "Local File",
                        coverGradientStart = 0xFF4FACFE,
                        coverGradientEnd = 0xFF00F2FE
                    )
                )
            }
        }
    } catch (e: Exception) {
        android.util.Log.e("queryLocalMusic", "Error reading local music", e)
    }

    return result
}
