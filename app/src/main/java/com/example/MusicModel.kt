package com.example

enum class TrackSource {
    STREAM,
    YOUTUBE,
    LOCAL
}

data class MusicTrack(
    val id: String,
    val title: String,
    val artist: String,
    val album: String = "Hi-Fi Studio Collection",
    val durationMs: Long = 0L,
    val mediaUri: String,
    val source: TrackSource = TrackSource.STREAM,
    val youtubeVideoId: String? = null,
    val thumbnailUrl: String? = null,
    val directAudioUrl: String? = null,
    val audioFormat: String = "24-bit / 96kHz FLAC",
    val bitRate: String = "1411 kbps",
    val coverGradientStart: Long = 0xFF8A2387,
    val coverGradientEnd: Long = 0xFFE94057
)

object MusicLibrary {
    val SAMPLE_STREAM_TRACKS = listOf(
        MusicTrack(
            id = "stream_1",
            title = "Cyber Horizon (Hi-Res Master)",
            artist = "Neon Matrix",
            album = "Hi-Fi Studio Sessions Vol. 1",
            durationMs = 195_000,
            mediaUri = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-1.mp3",
            source = TrackSource.STREAM,
            audioFormat = "24-bit / 96kHz Studio FLAC",
            bitRate = "1411 kbps",
            coverGradientStart = 0xFF8A2387,
            coverGradientEnd = 0xFFE94057
        ),
        MusicTrack(
            id = "stream_2",
            title = "Midnight Lofi Resonance",
            artist = "Aura Beats & Chillhop",
            album = "Analog Dreams",
            durationMs = 243_000,
            mediaUri = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-2.mp3",
            source = TrackSource.STREAM,
            audioFormat = "Direct Stream Digital DSD64",
            bitRate = "2822 kbps",
            coverGradientStart = 0xFF2A5298,
            coverGradientEnd = 0xFF1E3C72
        ),
        MusicTrack(
            id = "stream_3",
            title = "Sub-Bass Odyssey (Subwoofer Test)",
            artist = "Acoustic Dynamics Lab",
            album = "Deep Bass Audio Spectrum",
            durationMs = 210_000,
            mediaUri = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-3.mp3",
            source = TrackSource.STREAM,
            audioFormat = "32-bit / 192kHz Master",
            bitRate = "3072 kbps",
            coverGradientStart = 0xFF11998E,
            coverGradientEnd = 0xFF38EF7D
        ),
        MusicTrack(
            id = "stream_4",
            title = "Starlight Acoustic Prelude",
            artist = "Elysian Orchestra",
            album = "Symphonic Hi-Fi",
            durationMs = 312_000,
            mediaUri = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-4.mp3",
            source = TrackSource.STREAM,
            audioFormat = "24-bit / 88.2kHz FLAC",
            bitRate = "1280 kbps",
            coverGradientStart = 0xFFF12711,
            coverGradientEnd = 0xFFF5AF19
        )
    )

    val SAMPLE_YOUTUBE_TRACKS = listOf(
        MusicTrack(
            id = "yt_1",
            title = "Lofi Hip Hop Radio - Beats to Relax/Study",
            artist = "Lofi Girl",
            album = "YouTube Live / Master Audio",
            durationMs = 0L,
            mediaUri = "https://www.youtube.com/watch?v=jfKfPfyJRdk",
            source = TrackSource.YOUTUBE,
            youtubeVideoId = "jfKfPfyJRdk",
            audioFormat = "YouTube Audio Enhanced",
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
            audioFormat = "4K Music Video Stream",
            bitRate = "384 kbps Opus",
            coverGradientStart = 0xFF7F00FF,
            coverGradientEnd = 0xFFE100FF
        ),
        MusicTrack(
            id = "yt_3",
            title = "Coffee Shop Piano & Gentle Rain Ambience",
            artist = "Jazz Relax",
            album = "YouTube Ambience Master",
            durationMs = 0L,
            mediaUri = "https://www.youtube.com/watch?v=5qap5aO4i9A",
            source = TrackSource.YOUTUBE,
            youtubeVideoId = "5qap5aO4i9A",
            audioFormat = "Spatial Binaural Audio",
            bitRate = "320 kbps AAC",
            coverGradientStart = 0xFF3A1C71,
            coverGradientEnd = 0xFFFFAF7B
        )
    )
}
