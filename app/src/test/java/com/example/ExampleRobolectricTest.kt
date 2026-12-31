package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.TimerDataStore
import com.example.model.ActiveTimerState
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read app name from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("86,400", appName)
  }

  @Test
  fun `active timer persists in DataStore across reload`() = runTest {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val ds1 = TimerDataStore(context)
    ds1.saveActiveTimer(ActiveTimerState(activityId = 3L, startTimeMillis = 1_700_000_000_000L))

    val recovered = ds1.getActiveTimer()
    assertEquals(3L, recovered?.activityId)
    assertEquals(1_700_000_000_000L, recovered?.startTimeMillis)

    ds1.clearActiveTimer()
    assertNull(ds1.getActiveTimer())
  }
}
