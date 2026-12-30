package com.whustafree.mnumaster

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LauncherSmokeTest {

    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    private val folderNames = listOf(
        "Juegos", "Redes sociales", "Fotos y vídeo", "Productividad", "Viajes", "Herramientas", "Otras",
    )

    private fun anyFolderVisible(): Boolean =
        folderNames.any { rule.onAllNodesWithText(it).fetchSemanticsNodes().isNotEmpty() }

    @Test
    fun launcherShowsAtLeastOneFolderAfterLoadingApps() {
        rule.waitUntil(timeoutMillis = 15_000) { anyFolderVisible() }
    }

    @Test
    fun tappingFolderOpensGlassPanel() {
        rule.waitUntil(timeoutMillis = 15_000) { anyFolderVisible() }
        val name = folderNames.first { rule.onAllNodesWithText(it).fetchSemanticsNodes().isNotEmpty() }
        rule.onAllNodesWithText(name).onFirst().performClick()
        rule.waitUntil(timeoutMillis = 5_000) {
            rule.onAllNodesWithText(name).fetchSemanticsNodes().size >= 2
        }
    }
}
