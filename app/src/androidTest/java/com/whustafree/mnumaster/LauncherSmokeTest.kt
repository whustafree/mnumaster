package com.whustafree.mnumaster

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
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

    private val folderNames = listOf(
        "Comunicación", "Redes sociales", "Fotos y vídeo", "Juegos", "Productividad",
        "Compras", "Finanzas", "Salud", "Viajes", "Herramientas", "Otras",
        "Communication", "Social", "Photos & video", "Games", "Productivity",
        "Shopping", "Finance", "Health", "Travel", "Tools", "Other",
    )

    private fun anyFolderVisible(): Boolean =
        folderNames.any { rule.onAllNodesWithText(it).fetchSemanticsNodes().isNotEmpty() }

    @Test
    fun homeShowsFoldersAndSmartSearch() {
        rule.waitUntil(timeoutMillis = 20_000) { anyFolderVisible() }
        rule.onNodeWithText("Smart search  ·  IA").assertIsDisplayed()
    }

    @Test
    fun tappingFolderOpensGlassSheet() {
        rule.waitUntil(timeoutMillis = 20_000) { anyFolderVisible() }
        val name = folderNames.first { rule.onAllNodesWithText(it).fetchSemanticsNodes().isNotEmpty() }
        // En Smart Launcher: deslizar hacia arriba sobre la carpeta abre la carpeta
        rule.onAllNodesWithText(name).onFirst().performTouchInput { swipeUp() }
        rule.waitUntil(timeoutMillis = 8_000) {
            rule.onAllNodesWithText("arrastra una app", substring = true).fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun homeMenuOpensCustomizeOptions() {
        val s = InstrumentationRegistry.getInstrumentation().targetContext
        rule.waitUntil(timeoutMillis = 20_000) { anyFolderVisible() }
        rule.onAllNodesWithText("⋮").onFirst().performClick()
        rule.onNodeWithText(s.getString(R.string.customize)).performClick()
        rule.onNodeWithText(s.getString(R.string.show_clock)).assertIsDisplayed()
        rule.onNodeWithText(s.getString(R.string.folder_columns)).assertIsDisplayed()
    }

    @Test
    fun drawerSettingsButtonOpensSettings() {
        val s = InstrumentationRegistry.getInstrumentation().targetContext
        rule.waitUntil(timeoutMillis = 20_000) { anyFolderVisible() }
        rule.onNodeWithText("Smart search  ·  IA").performClick()
        rule.onAllNodesWithText("⋮").onLast().performClick()
        rule.onAllNodesWithText(s.getString(R.string.settings)).onLast().performClick()
        rule.onNodeWithText(s.getString(R.string.edit_categories)).assertIsDisplayed()
    }

    @Test
    fun leftPanelOpensAndOffersConfiguration() {
        val s = InstrumentationRegistry.getInstrumentation().targetContext
        rule.waitUntil(timeoutMillis = 20_000) { anyFolderVisible() }
        rule.onNodeWithText("‹").performClick()
        rule.onNodeWithText(s.getString(R.string.left_panel_title)).assertIsDisplayed()
        rule.onNodeWithText(s.getString(R.string.settings)).performClick()
        rule.onNodeWithText(s.getString(R.string.left_panel_direct)).assertIsDisplayed()
    }

    @Test
    fun drawerCanSwitchToSideCategories() {
        val s = InstrumentationRegistry.getInstrumentation().targetContext
        rule.waitUntil(timeoutMillis = 20_000) { anyFolderVisible() }
        rule.onNodeWithText("Smart search  ·  IA").performClick()
        rule.onAllNodesWithText("⋮").onLast().performClick()
        rule.onAllNodesWithText(s.getString(R.string.settings)).onLast().performClick()
        rule.onNodeWithText(s.getString(R.string.drawer_side)).performClick()
        rule.onNodeWithText(s.getString(R.string.cancel)).performClick()
        rule.onNodeWithText("Todas").assertIsDisplayed()
    }

    @Test
    fun favoritesBarIsEditable() {
        val s = InstrumentationRegistry.getInstrumentation().targetContext
        rule.waitUntil(timeoutMillis = 20_000) { anyFolderVisible() }
        rule.onNodeWithText("✎").performClick()
        rule.onNodeWithText(s.getString(R.string.edit_favorites)).assertIsDisplayed()
        rule.onNodeWithText(s.getString(R.string.add_app)).performClick()
        rule.onNodeWithText(s.getString(R.string.choose_app)).assertIsDisplayed()
    }

    @Test
    fun moreOptionsExposesSmartLauncherFeatures() {
        val s = InstrumentationRegistry.getInstrumentation().targetContext
        rule.waitUntil(timeoutMillis = 20_000) { anyFolderVisible() }
        rule.onAllNodesWithText("⋮").onFirst().performClick()
        rule.onNodeWithText(s.getString(R.string.more_options)).performClick()
        rule.onNodeWithText(s.getString(R.string.page_management)).assertIsDisplayed()
        rule.onNodeWithText(s.getString(R.string.pin_security)).assertIsDisplayed()
        rule.onNodeWithText(s.getString(R.string.backup_title)).assertIsDisplayed()
    }

    @Test
    fun smartSearchOpensDrawerWithThemes() {
        val s = InstrumentationRegistry.getInstrumentation().targetContext
        rule.waitUntil(timeoutMillis = 20_000) { anyFolderVisible() }
        rule.onNodeWithText("Smart search  ·  IA").performClick()
        rule.onNodeWithText(s.getString(R.string.all_apps_section)).assertIsDisplayed()
        rule.onAllNodesWithText("⋮").onLast().performClick()
        rule.onNodeWithText(s.getString(R.string.themes_button)).performClick()
        rule.onNodeWithText(s.getString(R.string.new_theme)).performClick()
        rule.onNodeWithText(s.getString(R.string.theme_opacity)).assertIsDisplayed()
    }
}
