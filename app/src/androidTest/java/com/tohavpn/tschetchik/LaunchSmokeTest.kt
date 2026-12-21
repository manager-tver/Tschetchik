package com.tohavpn.tschetchik

import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Launch smoke test: the app must open and stay alive on real Android
 * (run on emulators API 24 and 35 in CI). Any crash in Application.onCreate,
 * MainActivity composition or startup coroutines fails the test run.
 */
@RunWith(AndroidJUnit4::class)
class LaunchSmokeTest {

    @Test
    fun appLaunchesAndStaysOpen() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                assertFalse(activity.isFinishing)
                assertFalse(activity.isDestroyed)
                // Compose content must be attached to the window.
                val content = activity.findViewById<android.view.ViewGroup>(android.R.id.content)
                assertTrue(content.childCount > 0)
            }
            // Give startup coroutines (seed + alarm scheduling) time to run;
            // an uncaught crash there kills the process and fails this test.
            Thread.sleep(2_000)
            scenario.onActivity { activity ->
                assertFalse(activity.isFinishing)
                assertFalse(activity.isDestroyed)
            }
        }
    }
}
