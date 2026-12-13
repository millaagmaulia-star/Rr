package com.example

enum class TrackSource {
    YOUTUBE,
    LOCAL
}

data class MusicTrack(
    val id: String,
    val title: String,
    val artist: String,
    val album: String = "YouTube Music",
    val durationMs: Long = 0L,
    val mediaUri: String = "",
    val source: TrackSource = TrackSource.YOUTUBE,
    val youtubeVideoId: String? = null,
    val thumbnailUrl: String? = null,
    val directAudioUrl: String? = null,
    val audioFormat: String = "YouTube Hi-Res Stream",
    val bitRate: String = "384 kbps Opus",
    val coverGradientStart: Long = 0xFFFF512F,
    val coverGradientEnd: Long = 0xFFDD2476
)

object MusicLibrary {
    val FEATURED_YOUTUBE_TRACKS = listOf(
        MusicTrack(
            id = "yt_1",
            title = "Lofi Hip Hop Radio - Beats to Relax/Study",
            artist = "Lofi Girl",
            album = "YouTube Live Stream",
            durationMs = 0L,
            mediaUri = "https://www.youtube.com/watch?v=jfKfPfyJRdk",
            source = TrackSource.YOUTUBE,
            youtubeVideoId = "jfKfPfyJRdk",
            thumbnailUrl = "https://img.youtube.com/vi/jfKfPfyJRdk/hqdefault.jpg",
            audioFormat = "YouTube Live Audio",
            bitRate = "384 kbps Opus",
            coverGradientStart = 0xFFFF512F,
            coverGradientEnd = 0xFFDD2476
        ),
        MusicTrack(
            id = "yt_2",
            title = "Synthwave Radio - Chill Synth / Retro Beats",
            artist = "Lofi Girl Synthwave",
            album = "YouTube Music Video",
            durationMs = 0L,
            mediaUri = "https://www.youtube.com/watch?v=4xDzrJKXOOY",
            source = TrackSource.YOUTUBE,
            youtubeVideoId = "4xDzrJKXOOY",
            thumbnailUrl = "https://img.youtube.com/vi/4xDzrJKXOOY/hqdefault.jpg",
            audioFormat = "4K Music Video Stream",
            bitRate = "384 kbps Opus",
            coverGradientStart = 0xFF7F00FF,
            coverGradientEnd = 0xFFE100FF
        ),
        MusicTrack(
            id = "yt_3",
            title = "Coffee Shop Piano & Gentle Rain Ambience",
            artist = "Jazz Relax Cafe",
            album = "YouTube Ambience Master",
            durationMs = 222_000L,
            mediaUri = "https://www.youtube.com/watch?v=5qap5aO4i9A",
            source = TrackSource.YOUTUBE,
            youtubeVideoId = "5qap5aO4i9A",
            thumbnailUrl = "https://img.youtube.com/vi/5qap5aO4i9A/hqdefault.jpg",
            audioFormat = "Spatial Binaural Audio",
            bitRate = "320 kbps AAC",
            coverGradientStart = 0xFF3A1C71,
            coverGradientEnd = 0xFFFFAF7B
        ),
        MusicTrack(
            id = "yt_4",
            title = "Cyberpunk 2077 Night City Drive",
            artist = "Astral Throb",
            album = "Synthwave / Darkwave",
            durationMs = 271_000L,
            mediaUri = "https://www.youtube.com/watch?v=DWcJFNfaw9c",
            source = TrackSource.YOUTUBE,
            youtubeVideoId = "DWcJFNfaw9c",
            thumbnailUrl = "https://img.youtube.com/vi/DWcJFNfaw9c/hqdefault.jpg",
            audioFormat = "Hi-Fi Studio Mix",
            bitRate = "384 kbps Opus",
            coverGradientStart = 0xFF11998E,
            coverGradientEnd = 0xFF38EF7D
        ),
        MusicTrack(
            id = "yt_5",
            title = "Chillhop Essentials - Spring Beats",
            artist = "Chillhop Music",
            album = "Chillhop Records",
            durationMs = 195_000L,
            mediaUri = "https://www.youtube.com/watch?v=7NOSDKb0HlU",
            source = TrackSource.YOUTUBE,
            youtubeVideoId = "7NOSDKb0HlU",
            thumbnailUrl = "https://img.youtube.com/vi/7NOSDKb0HlU/hqdefault.jpg",
            audioFormat = "Audiophile Master",
            bitRate = "320 kbps AAC",
            coverGradientStart = 0xFFF12711,
            coverGradientEnd = 0xFFF5AF19
        )
    )
}
