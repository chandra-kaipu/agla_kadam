package com.aglakadam.app

import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import org.junit.Rule
import org.junit.Test

class ElderlyAccessibilityUiTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun onboardingThroughHomeBankCarPoliceMaintainsMinimumTouchTargets() {
        // Ensure clean setup flow or navigate from current state
        val hasContinue = runCatching {
            composeRule.onNodeWithText("Continue").fetchSemanticsNode()
        }.isSuccess

        if (hasContinue) {
            composeRule.onNodeWithText("Continue")
                .performScrollTo()
                .assertHeightIsAtLeast(56.dp)
                .performClick()
        }

        // Home screen matches 3 centered vertical blocks
        composeRule.onNodeWithText("BANK").assertIsDisplayed().assertHeightIsAtLeast(56.dp)
        composeRule.onNodeWithText("CAR").assertIsDisplayed().assertHeightIsAtLeast(56.dp)
        composeRule.onNodeWithText("POLICE STATION").assertIsDisplayed().assertHeightIsAtLeast(56.dp)

        // Bank screen matches 4 blocks
        composeRule.onNodeWithText("BANK").performClick()
        composeRule.onNodeWithText("DEPOSIT MONEY").assertIsDisplayed()
        composeRule.onNodeWithText("BORROW MONEY").assertIsDisplayed()
        composeRule.onNodeWithText("BANK TRANSFER").assertIsDisplayed()
        composeRule.onNodeWithText("CAMERA OPTION").assertIsDisplayed()

        composeRule.onNodeWithText("Back").performClick()

        // Car screen matches 3 blocks
        composeRule.onNodeWithText("CAR").performClick()
        composeRule.onNodeWithText("LEARNER LICENSE").assertIsDisplayed()
        composeRule.onNodeWithText("DRIVER LICENSE RENEWAL").assertIsDisplayed()
        composeRule.onNodeWithText("OWNERSHIP TRANSFER").assertIsDisplayed()

        composeRule.onNodeWithText("Back").performClick()

        // Police screen matches 2 blocks + 112 & 1930
        composeRule.onNodeWithText("POLICE STATION").performClick()
        composeRule.onNodeWithText("LOST ITEM ARTICLE").assertIsDisplayed()
        composeRule.onNodeWithText("WRITTEN COMPLAINT FORMAT").assertIsDisplayed()
        composeRule.onNodeWithText("Emergency: call 112").assertIsDisplayed().assertHeightIsAtLeast(56.dp)
    }
}
