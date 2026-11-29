package com.catco.app

import android.os.Bundle
import android.os.SystemClock
import android.util.Log
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.ComposeView
import androidx.fragment.app.FragmentActivity
import androidx.fragment.app.FragmentContainerView
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.ViewModelProvider
import com.catco.app.data.CatCoRepository
import com.catco.app.ui.CatCoApp
import com.catco.app.ui.CatCoModel
import com.catco.app.world.WorldBridge
import kotlinx.coroutines.launch
import org.godotengine.godot.Godot
import org.godotengine.godot.GodotFragment
import org.godotengine.godot.GodotHost
import org.godotengine.godot.plugin.GodotPlugin

class MainActivity : FragmentActivity(), GodotHost {
    private val model by lazy {
        ViewModelProvider(this, object : ViewModelProvider.Factory {
            override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T =
                modelClass.cast(CatCoModel(CatCoRepository.create(applicationContext)))!!
        })[CatCoModel::class.java]
    }
    private var worldFragment: GodotFragment? = null
    private var bridge: WorldBridge? = null
    internal var sceneInstance: String? = null
        private set
    private var sequence = 0
    private var requestedAt = 0L
    private val worldSelected = mutableStateOf(false)
    internal val worldRendered = mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        window.isNavigationBarContrastEnforced = false
        val container = FragmentContainerView(this).apply {
            id = R.id.world_container
            // The scene is a backdrop in Academia. Compose owns Android keyboard navigation.
            descendantFocusability = ViewGroup.FOCUS_BLOCK_DESCENDANTS
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
        }
        val compose = ComposeView(this).apply {
            setContent { CatCoApp(model, worldRendered.value, ::showWorld) }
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
            model.repository.recordVisit()
            Log.i(TAG, "world visit saved")
        }
    }

    private companion object {
        const val TAG = "CatCoWorld"
    }
}
