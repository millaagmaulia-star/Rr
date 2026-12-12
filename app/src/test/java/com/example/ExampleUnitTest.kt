package com.example

import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class ExampleUnitTest {
  @Test
  fun addition_isCorrect() {
    assertEquals(4, 2 + 2)
  }

  @Test
  fun testExtractVideoId() {
    assertEquals("jfKfPfyJRdk", extractYoutubeVideoId("jfKfPfyJRdk"))
    assertEquals("jfKfPfyJRdk", extractYoutubeVideoId("https://www.youtube.com/watch?v=jfKfPfyJRdk"))
    assertEquals("4xDzrJKXOOY", extractYoutubeVideoId("https://youtu.be/4xDzrJKXOOY"))
  }

  @Test
  fun testYouTubeSearchFallback() = runBlocking {
    val results = YouTubeExtractionService.searchYouTube("lofi")
    assertNotNull(results)
    assertTrue("Results should not be empty", results.isNotEmpty())
    val first = results.first()
    assertNotNull(first.videoId)
    assertTrue(first.videoId.isNotEmpty())
  }
}
