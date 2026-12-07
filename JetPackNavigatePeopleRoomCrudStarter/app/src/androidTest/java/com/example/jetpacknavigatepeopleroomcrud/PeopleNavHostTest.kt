package com.example.jetpacknavigatepeopleroomcrud

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.espresso.Espresso.pressBack
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
/**
 * UI tests for the two functional requirements of JetPackNavigatePeopleTypeSafe:
 *   1. The app shows the list of people.
 *   2. Tapping a person shows that person's details.
 */

@RunWith(AndroidJUnit4::class)
class PeopleNavHostTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    // --- Requirement 1: show the list of people ---
    @Before
    fun resetDatabase() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val dao = PeopleDatabase.getInstance(context).personDao()
        runBlocking {
            dao.deleteAll()
            dao.insertAll(
                listOf(
                    Person(name = "Ada", age = 36),
                    Person(name = "Bob", age = 24),
                    Person(name = "Cleo", age = 41),
                    Person(name = "Dan", age = 19)
                )
            )
        }
    }
    @Test
    fun peopleListScreen_showsAllFourPeople() {
        composeTestRule.onNodeWithText("Ada (36)").assertIsDisplayed()
        composeTestRule.onNodeWithText("Bob (24)").assertIsDisplayed()
        composeTestRule.onNodeWithText("Cleo (41)").assertIsDisplayed()
        composeTestRule.onNodeWithText("Dan (19)").assertIsDisplayed()
    }

    // --- Requirement 2: show the details of every person ---
    // One test per person, so a failure for one person doesn't hide a failure for another.

    @Test
    fun tappingAda_showsAdasDetails() {
        composeTestRule.onNodeWithText("Ada (36)").performClick()

        composeTestRule.onNodeWithText("Name: Ada").assertIsDisplayed()
        composeTestRule.onNodeWithText("Age: 36").assertIsDisplayed()
    }

    @Test
    fun tappingBob_showsBobsDetails() {
        composeTestRule.onNodeWithText("Bob (24)").performClick()

        composeTestRule.onNodeWithText("Name: Bob").assertIsDisplayed()
        composeTestRule.onNodeWithText("Age: 24").assertIsDisplayed()
    }

    @Test
    fun tappingCleo_showsCleosDetails() {
        composeTestRule.onNodeWithText("Cleo (41)").performClick()

        composeTestRule.onNodeWithText("Name: Cleo").assertIsDisplayed()
        composeTestRule.onNodeWithText("Age: 41").assertIsDisplayed()
    }

    @Test
    fun tappingDan_showsDansDetails() {
        composeTestRule.onNodeWithText("Dan (19)").performClick()

        composeTestRule.onNodeWithText("Name: Dan").assertIsDisplayed()
        composeTestRule.onNodeWithText("Age: 19").assertIsDisplayed()
    }

    // --- Supporting behavior: both ways of going back return to the list ---
    // Not one of the two stated requirements on its own, but required to
    // confirm the app can show *every* person's details in a single session,
    // and to confirm the back stack behaves correctly either way.

    @Test
    fun backButton_returnsToPeopleList() {
        composeTestRule.onNodeWithText("Cleo (41)").performClick()
        composeTestRule.onNodeWithText("Name: Cleo").assertIsDisplayed()

        composeTestRule.onNodeWithText("Back").performClick()

        composeTestRule.onNodeWithText("Ada (36)").assertIsDisplayed()
        composeTestRule.onNodeWithText("Bob (24)").assertIsDisplayed()
        composeTestRule.onNodeWithText("Cleo (41)").assertIsDisplayed()
        composeTestRule.onNodeWithText("Dan (19)").assertIsDisplayed()
    }

    @Test
    fun systemBackGesture_returnsToPeopleList() {
        composeTestRule.onNodeWithText("Bob (24)").performClick()
        composeTestRule.onNodeWithText("Name: Bob").assertIsDisplayed()

        pressBack()

        composeTestRule.onNodeWithText("Ada (36)").assertIsDisplayed()
        composeTestRule.onNodeWithText("Bob (24)").assertIsDisplayed()
        composeTestRule.onNodeWithText("Cleo (41)").assertIsDisplayed()
        composeTestRule.onNodeWithText("Dan (19)").assertIsDisplayed()
    }

    @Test
    fun canVisitEveryPersonsDetailsInOneSession() {
        for (expected in listOf(
            "Ada (36)" to ("Name: Ada" to "Age: 36"),
            "Bob (24)" to ("Name: Bob" to "Age: 24"),
            "Cleo (41)" to ("Name: Cleo" to "Age: 41"),
            "Dan (19)" to ("Name: Dan" to "Age: 19")
        )) {
            val (listEntry, details) = expected
            val (nameText, ageText) = details

            composeTestRule.onNodeWithText(listEntry).performClick()
            composeTestRule.onNodeWithText(nameText).assertIsDisplayed()
            composeTestRule.onNodeWithText(ageText).assertIsDisplayed()

            composeTestRule.onNodeWithText("Back").performClick()
        }
    }
}
