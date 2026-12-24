package de.drehtuer.nexttimetracker.data

import android.app.Application
import android.os.Build
import androidx.test.core.app.ApplicationProvider
import kotlin.test.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The tests of this module run against the Android version of the phone. */
@RunWith(RobolectricTestRunner::class)
class RobolectricSetupTest {
    @Test
    fun `runs on API 37`() {
        assertEquals(37, Build.VERSION.SDK_INT)
        assertEquals(37, ApplicationProvider.getApplicationContext<Application>().applicationInfo.minSdkVersion)
    }
}
