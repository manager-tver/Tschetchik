package com.tohavpn.tschetchik

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Launch test on the JVM (Robolectric): opens the real MainActivity with the
 * real composition, Room and DataStore wiring. Any crash during startup
 * (Application.onCreate, first composition, seeding coroutine) fails here.
 * Runs inside the regular `testDebugUnitTest` task in CI.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class LaunchRobolectricTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun appLaunchesAndShowsHome() {
        composeRule.onNodeWithText("TСчетчик").assertIsDisplayed()
        composeRule.onNodeWithText("Мои услуги").assertIsDisplayed()
    }
}
