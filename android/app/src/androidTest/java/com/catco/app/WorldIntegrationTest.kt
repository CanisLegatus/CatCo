package com.catco.app

import android.os.Debug
import android.util.Log
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.catco.app.data.PlayerDatabase
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.room.Room
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class WorldIntegrationTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun retainsOneSceneAcrossOneHundredScreenChanges() {
        compose.waitUntil(15_000) { compose.activity.sceneInstance != null }
        val initialScene = compose.activity.sceneInstance
        val initialEngine = compose.activity.godot
        assertNotNull(initialEngine)

        val before = pssKb()
        val startedAt = System.currentTimeMillis()
        repeat(50) {
            compose.onNodeWithText("Мир").performClick()
            compose.waitUntil(5_000) { compose.activity.worldRendered.value }
            compose.onNodeWithText("На главную").performClick()
            compose.waitUntil(5_000) { !compose.activity.worldRendered.value }
            assertEquals(initialScene, compose.activity.sceneInstance)
            assertEquals(initialEngine, compose.activity.godot)
        }
        Log.i("CatCoWorld", "stress test PSS KiB before=$before after=${pssKb()}")
        val database = Room.databaseBuilder(compose.activity.applicationContext, PlayerDatabase::class.java, "player.db").build()
        try {
            assertTrue((runBlocking { database.player().lastWorldVisit() } ?: 0L) >= startedAt)
        } finally {
            database.close()
        }
    }

    private fun pssKb(): Int = Debug.MemoryInfo().also { Debug.getMemoryInfo(it) }.totalPss
}
