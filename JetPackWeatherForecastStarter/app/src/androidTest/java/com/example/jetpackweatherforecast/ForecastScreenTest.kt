package com.example.jetpackweatherforecast

import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import org.junit.Rule
import org.junit.Test

class ForecastScreenTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    private fun ComposeTestRule.waitUntilDisplayed(text: String, timeoutMillis: Long = 10_000) {
        waitUntil(timeoutMillis) {
            onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun searchingForBenCat_selectingIt_showsItsChart() {
        composeTestRule.onNodeWithText("City").performTextInput("Ben Cat")
        composeTestRule.onNodeWithText("Search").performClick()
        composeTestRule.waitUntilDisplayed("Ben Cat")

        composeTestRule.onNodeWithText("Ben Cat", substring = true).performClick()
        composeTestRule.waitUntilDisplayed("daily high")
    }

    @Test
    fun searchingNonExistentCity_showsNoResultsMessage() {
        composeTestRule.onNodeWithText("City").performTextInput("zzzznonexistentcityxyz")
        composeTestRule.onNodeWithText("Search").performClick()
        composeTestRule.waitUntilDisplayed("No matching cities found.")
    }
}