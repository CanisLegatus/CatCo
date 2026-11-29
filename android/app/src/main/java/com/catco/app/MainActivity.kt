package com.catco.app

import android.os.Bundle
import android.os.SystemClock
import android.util.Log
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.fragment.app.FragmentContainerView
import androidx.lifecycle.lifecycleScope
import androidx.room.Room
import com.catco.app.data.PlayerDatabase
import com.catco.app.data.WorldVisit
import com.catco.app.world.WorldBridge
import kotlinx.coroutines.launch
import org.godotengine.godot.Godot
import org.godotengine.godot.GodotFragment
import org.godotengine.godot.GodotHost
import org.godotengine.godot.plugin.GodotPlugin

class MainActivity : FragmentActivity(), GodotHost {
    private val player by lazy {
        Room.databaseBuilder(applicationContext, PlayerDatabase::class.java, "player.db").build()
    }
    private var worldFragment: GodotFragment? = null
    private var bridge: WorldBridge? = null
    private var sceneInstance: String? = null
    private var sequence = 0
    private var requestedAt = 0L
    private val worldSelected = mutableStateOf(false)
    private val worldRendered = mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = FragmentContainerView(this).apply { id = R.id.world_container }
        val compose = ComposeView(this).apply {
            setContent {
                MaterialTheme {
                    val inWorld = worldSelected.value
                    BackHandler(inWorld) { showWorld(false) }
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = if (inWorld && worldRendered.value) Color.Transparent else Color(0xFFFBF6EF),
                    ) {
                        Column(
                            modifier = Modifier.systemBarsPadding().padding(24.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(if (inWorld) "Кошачий мир в разработке" else "CatCo")
                            Button(onClick = { showWorld(!inWorld) }) {
                                Text(if (inWorld) "На главную" else "Кошачий мир")
                            }
                        }
                    }
                }
            }
        }
        val match = ViewGroup.LayoutParams.MATCH_PARENT
        setContentView(FrameLayout(this).apply {
            addView(container, FrameLayout.LayoutParams(match, match))
            addView(compose, FrameLayout.LayoutParams(match, match))
        })
        worldFragment = supportFragmentManager.findFragmentById(container.id) as? GodotFragment
            ?: GodotFragment().also {
                supportFragmentManager.beginTransaction().add(container.id, it).commitNow()
            }
    }

    override fun getActivity() = this

    override fun getGodot(): Godot? = worldFragment?.godot

    override fun getHostPlugins(engine: Godot): Set<GodotPlugin> {
        val plugin = WorldBridge(engine, ::onWorldReady, ::onWorldVisibilityApplied)
        bridge = plugin
        return setOf(plugin)
    }

    private fun showWorld(shown: Boolean) {
        worldSelected.value = shown
        if (!shown) worldRendered.value = false
        sendVisibility()
    }

    private fun onWorldReady(instance: String) {
        sceneInstance = instance
        Log.i(TAG, "world ready instance=$instance")
        sendVisibility()
    }

    private fun sendVisibility() {
        if (sceneInstance == null) return
        requestedAt = SystemClock.elapsedRealtime()
        bridge?.setWorldVisible(worldSelected.value, ++sequence)
    }

    private fun onWorldVisibilityApplied(instance: String, request: Int, shown: Boolean) {
        if (sceneInstance != instance || request != sequence) return
        worldRendered.value = shown
        val elapsed = SystemClock.elapsedRealtime() - requestedAt
        Log.i(TAG, "world applied instance=$instance request=$request shown=$shown elapsedMs=$elapsed")
        if (shown) lifecycleScope.launch {
            player.player().recordVisit(WorldVisit(lastOpenedAt = System.currentTimeMillis()))
            Log.i(TAG, "world visit saved")
        }
    }

    private companion object {
        const val TAG = "CatCoWorld"
    }
}
