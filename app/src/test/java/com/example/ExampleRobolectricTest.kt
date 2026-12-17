package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.test.core.app.ApplicationProvider
import com.example.viewmodel.DynamicIslandViewModel
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `app name matches DENZ Dynamic Island`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("DENZ' Dynamic Island", appName)
    }

    @Test
    fun `launch dual split demo and expand island`() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        val viewModel = DynamicIslandViewModel(app)

        composeRule.setContent {
            CapsuleApp(viewModel = viewModel)
        }

        composeRule.onNodeWithTag("dynamic_island_pill").assertIsDisplayed()
        composeRule.onNodeWithTag("idle_pill_time", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("idle_pill_battery", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("launch_split_demo_button").performClick()
        composeRule.onNodeWithTag("dynamic_island_split_bubble").assertIsDisplayed()

        // Tapping split bubble focuses Media and expands it
        composeRule.onNodeWithTag("dynamic_island_split_bubble").performClick()
        composeRule.onNodeWithTag("island_media_play_pause").assertIsDisplayed()

        // Touching outside the expanded card collapses back to compact split pill
        composeRule.onNodeWithTag("island_outside_scrim").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("dynamic_island_split_bubble").assertIsDisplayed()

        // Expand again and swipe up on the card to collapse back to compact
        composeRule.onNodeWithTag("dynamic_island_pill").performClick()
        composeRule.onNodeWithTag("island_media_play_pause").assertIsDisplayed()
        composeRule.onNodeWithTag("dynamic_island_pill").performTouchInput { swipeUp() }
        composeRule.onNodeWithTag("dynamic_island_split_bubble").assertIsDisplayed()

        // Switch to Studio tab and verify preset card
        composeRule.onNodeWithTag("nav_tab_studio").performClick()
        composeRule.onNodeWithTag("preset_floating").performClick()

        // Switch to Gestures tab and verify remote pad
        composeRule.onNodeWithTag("nav_tab_inspector").performClick()
        composeRule.onNodeWithTag("gesture_remote_pad").assertIsDisplayed()
    }
}
