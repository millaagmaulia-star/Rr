package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("r-music", appName)
  }

  @Test
  fun `verify dsp presets and default tracks`() {
    val presets = AudioDspManager.PRESETS
    assertEquals(true, presets.isNotEmpty())
    val hifiPreset = presets.find { it.name == "Hi-Fi Studio" }
    assertEquals(true, hifiPreset != null)
    assertEquals(true, MusicLibrary.FEATURED_YOUTUBE_TRACKS.isNotEmpty())
  }

  @Test
  fun `test launch MainActivity without crash`() {
    val controller = Robolectric.buildActivity(MainActivity::class.java)
    controller.create().start().resume().visible()
  }
}
