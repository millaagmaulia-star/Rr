package com.example

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.OkHttpClient
import okhttp3.RequestBody.Companion.toRequestBody
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.downloader.Downloader
import org.schabi.newpipe.extractor.downloader.Request
import org.schabi.newpipe.extractor.downloader.Response
import org.schabi.newpipe.extractor.search.SearchInfo
import org.schabi.newpipe.extractor.stream.StreamInfo
import org.schabi.newpipe.extractor.stream.StreamInfoItem
import java.util.concurrent.TimeUnit

data class YouTubeSearchResult(
    val videoId: String,
    val title: String,
    val channelName: String,
    val thumbnailUrl: String,
    val durationText: String = "",
    val directAudioUrl: String? = null
)

/**
 * Custom OkHttp-based Downloader for NewPipeExtractor
 */
class OkHttpDownloader(private val client: OkHttpClient) : Downloader() {
    override fun execute(request: Request): Response {
        val httpMethod = request.httpMethod()
        val url = request.url()
        val headers = request.headers()
        val dataToSend = request.dataToSend()

        val reqBuilder = okhttp3.Request.Builder()
            .method(
                httpMethod,
                dataToSend?.toRequestBody("application/json".toMediaTypeOrNull())
            )
            .url(url)
            .addHeader("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36")

        headers.forEach { (key, values) ->
            values.forEach { v -> reqBuilder.addHeader(key, v) }
        }

        val response = client.newCall(reqBuilder.build()).execute()
        val responseBody = response.body?.string() ?: ""
        val responseHeaders = mutableMapOf<String, List<String>>()
        response.headers.names().forEach { name ->
            responseHeaders[name] = response.headers(name)
        }

        return Response(
            response.code,
            response.message,
            responseHeaders,
            responseBody,
            response.request.url.toString()
        )
    }
}

/**
 * Service managing YouTube Search and direct audio stream extraction
 */
object YouTubeExtractionService {

    private const val TAG = "YouTubeExtractor"

    private fun safeLogD(tag: String, msg: String) {
        try {
            android.util.Log.d(tag, msg)
        } catch (_: Throwable) {
            println("[$tag] $msg")
        }
    }

    private fun safeLogW(tag: String, msg: String, tr: Throwable? = null) {
        try {
            android.util.Log.w(tag, msg, tr)
        } catch (_: Throwable) {
            println("[$tag] $msg ${tr?.message ?: ""}")
        }
    }

    val okHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    private var isInitialized = false

    @Synchronized
    fun ensureInitialized() {
        if (!isInitialized) {
            try {
                NewPipe.init(OkHttpDownloader(okHttpClient))
                isInitialized = true
                safeLogD(TAG, "NewPipeExtractor initialized successfully")
            } catch (e: Throwable) {
                safeLogW(TAG, "NewPipeExtractor init warning: ${e.message}")
            }
        }
    }

    /**
     * Search YouTube for songs, artists, or URLs
     */
    suspend fun searchYouTube(query: String): List<YouTubeSearchResult> = withContext(Dispatchers.IO) {
        ensureInitialized()
        val trimmed = query.trim()
        if (trimmed.isBlank()) return@withContext emptyList()

        val potentialVideoId = extractYoutubeVideoId(trimmed)
        if (potentialVideoId.length == 11 && !potentialVideoId.contains(" ")) {
            return@withContext listOf(
                YouTubeSearchResult(
                    videoId = potentialVideoId,
                    title = "YouTube Video ($potentialVideoId)",
                    channelName = "YouTube Stream",
                    thumbnailUrl = "https://img.youtube.com/vi/$potentialVideoId/hqdefault.jpg",
                    durationText = "Live / Video"
                )
            )
        }

        val results = mutableListOf<YouTubeSearchResult>()

        try {
            val searchInfo = SearchInfo.getInfo(
                ServiceList.YouTube,
                ServiceList.YouTube.searchQHFactory.fromQuery(trimmed)
            )

            for (item in searchInfo.relatedItems) {
                if (item is StreamInfoItem) {
                    val videoId = extractYoutubeVideoId(item.url)
                    val thumbnail = "https://img.youtube.com/vi/$videoId/hqdefault.jpg"

                    val durationStr = if (item.duration > 0) {
                        val min = item.duration / 60
                        val sec = item.duration % 60
                        "%d:%02d".format(min, sec)
                    } else ""

                    results.add(
                        YouTubeSearchResult(
                            videoId = videoId,
                            title = item.name,
                            channelName = item.uploaderName ?: "Artist",
                            thumbnailUrl = thumbnail,
                            durationText = durationStr
                        )
                    )
                }
            }
        } catch (e: Throwable) {
            safeLogW(TAG, "NewPipe search threw: ${e.message}, falling back to curated suggestions", e)
        }

        if (results.isEmpty()) {
            results.addAll(getFallbackSearchResults(trimmed))
        }

        results
    }

    /**
     * Extracts direct playable audio stream URL for ExoPlayer
     */
    suspend fun extractDirectAudioUrl(videoId: String): String? = withContext(Dispatchers.IO) {
        ensureInitialized()
        try {
            val streamInfo = StreamInfo.getInfo(
                ServiceList.YouTube,
                "https://www.youtube.com/watch?v=$videoId"
            )

            val audioStream = streamInfo.audioStreams.maxByOrNull { it.averageBitrate }
                ?: streamInfo.audioStreams.firstOrNull()

            if (audioStream != null && !audioStream.content.isNullOrBlank()) {
                safeLogD(TAG, "Extracted direct audio stream: ${audioStream.format} @ ${audioStream.averageBitrate} kbps")
                return@withContext audioStream.content
            }
        } catch (e: Throwable) {
            safeLogW(TAG, "Direct audio extraction error: ${e.message}", e)
        }

        null
    }

    /**
     * Fallback curated list matching user's search query
     */
    private fun getFallbackSearchResults(query: String): List<YouTubeSearchResult> {
        val q = query.lowercase()
        val allCurated = listOf(
            YouTubeSearchResult(
                videoId = "jfKfPfyJRdk",
                title = "Lofi Hip Hop Radio - Beats to Relax/Study",
                channelName = "Lofi Girl",
                thumbnailUrl = "https://img.youtube.com/vi/jfKfPfyJRdk/hqdefault.jpg",
                durationText = "Live"
            ),
            YouTubeSearchResult(
                videoId = "4xDzrJKXOOY",
                title = "Synthwave Radio - Chill Synth / Retro Beats 24/7",
                channelName = "Lofi Girl Synthwave",
                thumbnailUrl = "https://img.youtube.com/vi/4xDzrJKXOOY/hqdefault.jpg",
                durationText = "Live"
            ),
            YouTubeSearchResult(
                videoId = "5qap5aO4i9A",
                title = "Coffee Shop Piano & Gentle Rain Ambience (Hi-Fi)",
                channelName = "Jazz Relax Cafe",
                thumbnailUrl = "https://img.youtube.com/vi/5qap5aO4i9A/hqdefault.jpg",
                durationText = "3:42:15"
            ),
            YouTubeSearchResult(
                videoId = "DWcJFNfaw9c",
                title = "Synthwave / Cyberpunk 2077 Night City Drive",
                channelName = "Astral Throb",
                thumbnailUrl = "https://img.youtube.com/vi/DWcJFNfaw9c/hqdefault.jpg",
                durationText = "45:10"
            ),
            YouTubeSearchResult(
                videoId = "7NOSDKb0HlU",
                title = "Chillhop Essentials - Spring Chill Beats",
                channelName = "Chillhop Music",
                thumbnailUrl = "https://img.youtube.com/vi/7NOSDKb0HlU/hqdefault.jpg",
                durationText = "1:15:20"
            ),
            YouTubeSearchResult(
                videoId = "1fueZCTYkpA",
                title = "Acoustic Guitar Masterclass - Audiophile Recording",
                channelName = "Audiophile Strings",
                thumbnailUrl = "https://img.youtube.com/vi/1fueZCTYkpA/hqdefault.jpg",
                durationText = "4:30"
            )
        )

        val filtered = allCurated.filter {
            it.title.lowercase().contains(q) || it.channelName.lowercase().contains(q)
        }

        return if (filtered.isNotEmpty()) filtered else allCurated
    }
}
