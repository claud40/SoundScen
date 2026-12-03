package com.soundscene.app

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.navigation.compose.ComposeNavigator
import androidx.navigation.testing.TestNavHostController
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.soundscene.app.ui.components.SoundSceneBottomBar
import com.soundscene.app.ui.navigation.Screen
import com.soundscene.app.ui.theme.SoundSceneTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MainNavigationUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun bottomNavigationDisplaysAllFiveTabsAndNavigates() {
        var navigatedRoute = Screen.Home.route
        val navController = TestNavHostController(ApplicationProvider.getApplicationContext()).apply {
            navigatorProvider.addNavigator(ComposeNavigator())
        }

        composeRule.setContent {
            SoundSceneTheme {
                SoundSceneBottomBar(
                    currentRoute = Screen.Home.route,
                    onNavigate = { route -> navigatedRoute = route }
                )
            }
        }

        composeRule.onNodeWithText("Home").assertIsDisplayed()
        composeRule.onNodeWithText("Music").assertIsDisplayed()
        composeRule.onNodeWithText("Movies").assertIsDisplayed()
        composeRule.onNodeWithText("Discoveries").assertIsDisplayed()
        composeRule.onNodeWithText("Profile").assertIsDisplayed()

        composeRule.onNodeWithText("Movies").performClick()
        assertEquals(Screen.Movies.route, navigatedRoute)

        composeRule.onNodeWithText("Discoveries").performClick()
        assertEquals(Screen.Discoveries.route, navigatedRoute)

        composeRule.onNodeWithText("Profile").performClick()
        assertEquals(Screen.Profile.route, navigatedRoute)
    }
}
