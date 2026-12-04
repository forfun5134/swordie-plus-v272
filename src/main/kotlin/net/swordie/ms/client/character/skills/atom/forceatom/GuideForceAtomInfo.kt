package net.swordie.ms.client.character.skills.atom.forceatom

import net.swordie.ms.util.Rect

/** A guide force atom: what it follows and the rect it is drawn in. */
class GuideForceAtomInfo {

    @JvmField
    var type: Int = 0

    @JvmField
    var faKey: Int = 0

    @JvmField
    var chrId: Int = 0

    @JvmField
    var interactionObjId: Int = 0

    @JvmField
    var mobId: Int = 0

    // Type 2
    @JvmField
    var count: Int = 0

    @JvmField
    var flip: Boolean = false

    // Type 3
    @JvmField
    var path1: Int = 0

    @JvmField
    var path2: Int = 0

    // Default
    @JvmField
    var rect: Rect? = null
}
