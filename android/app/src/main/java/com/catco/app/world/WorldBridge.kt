package com.catco.app.world

import org.godotengine.godot.Godot
import org.godotengine.godot.plugin.GodotPlugin
import org.godotengine.godot.plugin.SignalInfo
import org.godotengine.godot.plugin.UsedByGodot

class WorldBridge(
    godot: Godot,
    private val ready: (String) -> Unit,
    private val applied: (String, Int, Boolean) -> Unit,
) : GodotPlugin(godot) {
    override fun getPluginName() = "CatCoBridge"

    override fun getPluginSignals() = setOf(
        SignalInfo("visibility_changed", Boolean::class.javaObjectType, Int::class.javaObjectType),
    )

    fun setWorldVisible(shown: Boolean, sequence: Int) {
        emitSignal("visibility_changed", shown, sequence)
    }

    @UsedByGodot
    fun worldReady(instance: String) {
        runOnHostThread { ready(instance) }
    }

    @UsedByGodot
    fun worldVisibilityApplied(instance: String, sequence: Int, shown: Boolean) {
        runOnHostThread { applied(instance, sequence, shown) }
    }
}
