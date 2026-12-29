package de.drehtuer.nexttimetracker

import android.app.Application
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import androidx.test.core.app.ApplicationProvider
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The data stays on the phone (design D10). */
@RunWith(RobolectricTestRunner::class)
class ManifestTest {
    private val app = ApplicationProvider.getApplicationContext<Application>()

    @Test
    fun `Android does not back up the app`() {
        assertEquals(0, app.applicationInfo.flags and ApplicationInfo.FLAG_ALLOW_BACKUP)
    }

    @Test
    fun `the app does not request the network`() {
        val info = app.packageManager.getPackageInfo(app.packageName, PackageManager.GET_PERMISSIONS)
        assertFalse(info.requestedPermissions.orEmpty().any { it.startsWith("android.permission.") })
    }

    @Test
    fun `no other app can reach the widgets`() {
        val info = app.packageManager.getPackageInfo(app.packageName, PackageManager.GET_RECEIVERS)
        val own = info.receivers.orEmpty().filter { it.name.startsWith("de.drehtuer.nexttimetracker.") }
        assertEquals(4, own.size)
        assertFalse(own.any { it.exported })
    }

    @Test
    fun `other apps can only open the app itself`() {
        val info = app.packageManager.getPackageInfo(app.packageName, PackageManager.GET_ACTIVITIES)
        val own = info.activities.orEmpty().filter { it.name.startsWith("de.drehtuer.nexttimetracker.") }
        assertEquals(listOf(MainActivity::class.java.name), own.filter { it.exported }.map { it.name })
    }
}
