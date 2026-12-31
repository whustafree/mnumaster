package com.whustafree.mnumaster

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LauncherSmokeTest {

    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    private val strings by lazy { InstrumentationRegistry.getInstrumentation().targetContext }

    private fun anyFolderVisible(): Boolean =
        listOf("Comunicación", "Redes sociales", "Fotos y vídeo", "Juegos", "Productividad", "Compras", "Finanzas", "Salud", "Viajes", "Herramientas", "Otras")
            .any { rule.onAllNodesWithText(it).fetchSemanticsNodes().isNotEmpty() }

    @Test
    fun homeShowsFoldersAndSmartSearch() {
        rule.waitUntil(timeoutMillis = 15_000) { anyFolderVisible() }
        rule.onNodeWithText("Smart search  ·  IA").assertIsDisplayed()
    }

    @Test
    fun tappingFolderOpensGlassSheet() {
        rule.waitUntil(timeoutMillis = 15_000) { anyFolderVisible() }
        val name = listOf("Comunicación", "Redes sociales", "Fotos y vídeo", "Juegos", "Productividad", "Otras")
            .first { rule.onAllNodesWithText(it).fetchSemanticsNodes().isNotEmpty() }
        rule.onAllNodesWithText(name).onFirst().performClick()
        rule.waitUntil(timeoutMillis = 5_000) {
            rule.onAllNodesWithText("mantén pulsada una app", substring = true).fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun smartSearchOpensDrawerWithThemes() {
        rule.waitUntil(timeoutMillis = 15_000) { anyFolderVisible() }
        rule.onNodeWithText("Smart search  ·  IA").performClick()
        rule.onNodeWithText("IA").assertIsDisplayed()
        rule.onNodeWithText("🎨").performClick()
        rule.onNodeWithText(strings.getString(R.string.new_theme)).performClick()
        rule.onNodeWithText(strings.getString(R.string.theme_opacity)).assertIsDisplayed()
    }
}
