package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.auth.isFirebaseConfigured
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
    assertEquals("GanadoPro", appName)
  }

  @Test
  fun `firebase configuration matches packaged google services resources`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val hasAppIdRes = context.resources.getIdentifier("google_app_id", "string", context.packageName) != 0
    assertEquals(hasAppIdRes, isFirebaseConfigured(context))
  }
}
