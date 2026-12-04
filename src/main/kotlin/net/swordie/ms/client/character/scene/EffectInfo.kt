package net.swordie.ms.client.character.scene

import net.swordie.ms.enums.SceneType

/** One effect a scene shows: its type, the effect to play, when and where. */
class EffectInfo {

    var type: SceneType? = null

    var visual: String? = null

    var start: Int = 0

    var duration: Int = 0

    var x: Int = 0

    var y: Int = 0

    var z: Int = 0

    /** the field the effect plays in */
    var field: Int = 0
}
