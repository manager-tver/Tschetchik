package com.tohavpn.tschetchik

import android.os.Looper
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Launch test on the JVM (Robolectric): starts the real MainActivity through
 * its full lifecycle with the real composition, Room and DataStore wiring.
 * Any crash during startup (first composition, seeding coroutine, tutorial
 * of the home screen) fails here. Runs inside `testDebugUnitTest` in CI.
 *
 * Note: Robolectric cannot load our custom Application subclass in this
 * setup (ClassNotFoundException from the sandbox loader), so the stock
 * Application is used; the custom one only creates a notification channel
 * inside runCatching and is not on the critical path.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = android.app.Application::class)
class LaunchRobolectricTest {

    @Test
    fun appLaunchesAndShowsContent() {
        Robolectric.buildActivity(MainActivity::class.java).setup().use { controller ->
            val activity = controller.get()
            Shadows.shadowOf(Looper.getMainLooper()).idle()

            assertFalse(activity.isFinishing)
            assertFalse(activity.isDestroyed)

            val content = activity.findViewById<android.view.ViewGroup>(android.R.id.content)
            assertTrue("Compose content must be attached", content.childCount > 0)
        }
    }
}
