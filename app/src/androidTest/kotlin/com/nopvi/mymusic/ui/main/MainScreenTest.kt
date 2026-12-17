package com.nopvi.mymusic.ui.main

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.nopvi.mymusic.MainActivity
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MainScreenTest {
    @get:Rule
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun homeShowsDiscoveryAndLibraryNavigation() {
        composeTestRule.onNodeWithText("Your music, your way.").assertExists()
        composeTestRule.onNodeWithText("Library").assertExists()
    }
}
