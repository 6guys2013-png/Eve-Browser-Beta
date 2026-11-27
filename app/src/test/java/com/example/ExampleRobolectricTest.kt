package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Eve Browser", appName)
  }

  @Test
  fun `ad blocker blocks known ad networks and allows primary host`() {
    org.junit.Assert.assertTrue(
      com.example.browser.AdBlocker.isAdRequest(
        "https://pagead2.googlesyndication.com/pagead/js/adsbygoogle.js",
        "en.wikipedia.org"
      )
    )
    org.junit.Assert.assertFalse(
      com.example.browser.AdBlocker.isAdRequest(
        "https://en.wikipedia.org/wiki/Sunset",
        "en.wikipedia.org"
      )
    )
  }

  @Test
  fun `omnibox resolves urls and search queries`() {
    assertEquals(
      "https://wikipedia.org",
      com.example.browser.UrlUtils.resolveInputToUrl(
        "wikipedia.org",
        com.example.data.SearchEngine.DUCKDUCKGO
      )
    )
    assertEquals(
      "https://duckduckgo.com/?q=retro+sunset",
      com.example.browser.UrlUtils.resolveInputToUrl(
        "retro sunset",
        com.example.data.SearchEngine.DUCKDUCKGO
      )
    )
  }
}
