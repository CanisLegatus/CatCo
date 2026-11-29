extends Node2D

var bridge: Object
var instance_id := str(get_instance_id())

func _ready() -> void:
	get_tree().paused = true
	if Engine.has_singleton("CatCoBridge"):
		bridge = Engine.get_singleton("CatCoBridge")
		bridge.connect("visibility_changed", _set_world_visible)
		bridge.worldReady(instance_id)

func _set_world_visible(shown: bool, sequence: int) -> void:
	get_tree().paused = not shown
	AudioServer.set_bus_mute(0, not shown)
	RenderingServer.render_loop_enabled = shown
	bridge.worldVisibilityApplied(instance_id, sequence, shown)
