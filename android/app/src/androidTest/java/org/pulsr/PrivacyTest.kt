package org.pulsr

import android.Manifest.permission.*
import android.content.pm.PackageManager
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Test

class PrivacyTest {
    @Test fun offlinePermissions() {
        val app = InstrumentationRegistry.getInstrumentation().targetContext
        val permissions = app.packageManager.getPackageInfo(app.packageName,
            PackageManager.GET_PERMISSIONS).requestedPermissions.orEmpty().toSet()
        assertTrue(permissions.containsAll(listOf(BLUETOOTH_CONNECT, BLUETOOTH_SCAN,
            FOREGROUND_SERVICE, FOREGROUND_SERVICE_CONNECTED_DEVICE, POST_NOTIFICATIONS)))
        assertFalse(permissions.contains(INTERNET))
        assertFalse(permissions.contains(ACCESS_FINE_LOCATION))
    }
}
