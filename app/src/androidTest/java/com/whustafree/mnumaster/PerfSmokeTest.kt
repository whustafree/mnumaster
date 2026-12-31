package com.whustafree.mnumaster

import android.util.Log
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PerfSmokeTest {

    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    private val s by lazy { InstrumentationRegistry.getInstrumentation().targetContext }
    private val folders = listOf(
        "Comunicación", "Redes sociales", "Fotos y vídeo", "Juegos", "Productividad",
        "Compras", "Finanzas", "Salud", "Viajes", "Herramientas", "Otras",
        "Communication", "Social", "Photos & video", "Games", "Productivity",
        "Shopping", "Finance", "Health", "Travel", "Tools", "Other",
    )

    private fun folderVisible(): Boolean =
        folders.any { rule.onAllNodesWithText(it).fetchSemanticsNodes().isNotEmpty() }

    @Test
    fun measureUiTimes() {
        val t0 = System.nanoTime()
        rule.waitUntil(timeoutMillis = 20_000) { folderVisible() }
        Log.i("MNU_PERF", "home_visible_ms=${(System.nanoTime() - t0) / 1_000_000}")

        val t1 = System.nanoTime()
        val name = folders.first { rule.onAllNodesWithText(it).fetchSemanticsNodes().isNotEmpty() }
        rule.onAllNodesWithText(name).onFirst().performTouchInput { swipeUp() }
        rule.waitUntil(timeoutMillis = 10_000) {
            rule.onAllNodesWithText("arrastra una app", substring = true).fetchSemanticsNodes().isNotEmpty()
        }
        Log.i("MNU_PERF", "folder_visible_ms=${(System.nanoTime() - t1) / 1_000_000}")
        rule.onNodeWithText("✕").performClick()

        val t2 = System.nanoTime()
        rule.onNodeWithText("Smart search  ·  IA").performClick()
        rule.waitUntil(timeoutMillis = 10_000) {
            rule.onAllNodesWithText(s.getString(R.string.all_apps_section)).fetchSemanticsNodes().isNotEmpty() ||
                rule.onAllNodesWithText("Todas").fetchSemanticsNodes().isNotEmpty()
        }
        Log.i("MNU_PERF", "drawer_visible_ms=${(System.nanoTime() - t2) / 1_000_000}")
    }
}
