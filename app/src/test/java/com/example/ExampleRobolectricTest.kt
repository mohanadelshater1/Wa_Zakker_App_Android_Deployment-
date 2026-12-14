package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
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
    assertEquals("Wa Zakker - وذكّر", appName)
  }

  @Test
  fun `verify raw resources exist and can be loaded`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val resources = context.resources
    
    val adhanMakkahId = R.raw.adhan_makkah
    val adhanMadinahId = R.raw.adhan_madinah
    val adhanEgyptId = R.raw.adhan_egypt

    resources.openRawResource(adhanMakkahId).use { stream ->
      assertNotNull("adhan_makkah stream is null", stream)
      val bytes = stream.readBytes()
      org.junit.Assert.assertTrue("adhan_makkah is empty", bytes.size > 100_000)
    }

    resources.openRawResource(adhanMadinahId).use { stream ->
      assertNotNull("adhan_madinah stream is null", stream)
      val bytes = stream.readBytes()
      org.junit.Assert.assertTrue("adhan_madinah is empty", bytes.size > 100_000)
    }

    resources.openRawResource(adhanEgyptId).use { stream ->
      assertNotNull("adhan_egypt stream is null", stream)
      val bytes = stream.readBytes()
      org.junit.Assert.assertTrue("adhan_egypt is empty", bytes.size > 100_000)
    }

    resources.openRawResourceFd(adhanMakkahId)?.use { afd ->
      org.junit.Assert.assertTrue("adhan_makkah length should be > 0", afd.length > 0)
    }
    resources.openRawResourceFd(adhanMadinahId)?.use { afd ->
      org.junit.Assert.assertTrue("adhan_madinah length should be > 0", afd.length > 0)
    }
    resources.openRawResourceFd(adhanEgyptId)?.use { afd ->
      org.junit.Assert.assertTrue("adhan_egypt length should be > 0", afd.length > 0)
    }
  }
}
