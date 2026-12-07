package com.example.jetpackweatherforecast

import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Rule
import org.junit.Test

class BenCatWeatherScreenTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    // The real network call runs on Dispatchers.IO, entirely outside Compose's
    // test-synchronization clock — performClick() returning proves nothing about
    // whether the response has arrived yet. See the lecture's "synchronization
    // race" section: this polls the real UI with a bounded timeout instead of
    // asserting immediately after the click.
    private fun ComposeTestRule.waitUntilDisplayed(text: String, timeoutMillis: Long = 10_000) {
        waitUntil(timeoutMillis) {
            onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun tappingBenCat_eventuallyShowsATemperature() {
        composeTestRule.onNodeWithText("Ben Cat").performClick()
        composeTestRule.waitUntilDisplayed("°C")

        composeTestRule.onAllNodesWithText("°C", substring = true)
            .fetchSemanticsNodes()
            .also { assert(it.isNotEmpty()) { "Expected a temperature reading on screen" } }
    }
}
