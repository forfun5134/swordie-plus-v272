package net.swordie.ms.client.character.skills.info

import net.swordie.ms.jwzlib.WzObject
import net.swordie.ms.jwzlib.WzProperty
import net.swordie.ms.util.Position
import java.awt.Point
import java.io.IOException
import java.io.RandomAccessFile
import java.util.ArrayList

/**
 * Created on 08/06/2020.
 *
 * @author Asura
 */
class SecondAtomInfo {
    private var dataIndex: Int = 0 // acts as template Id
    private var attackableCount: Int = 0 // acts as max attack count
    private var enableDelay: Int = 0
    private var createDelay: Int = 0
    private var expire: Int = 0
    private var rotate: Int = 0
    private var groupEvent: Int = 0
    private var firstAngleRange: Int = 0
    private var firstAngleStart: Int = 0
    private var position: Position = Position()
    private var customList: MutableList<Int> = ArrayList()
    private var extraPosList: MutableList<Position> = ArrayList()
    private var collisionCheck: Int = 0
    private var localOnly: Boolean = false

    constructor()

    fun getDataIndex(): Int = dataIndex

    fun setDataIndex(dataIndex: Int) {
        this.dataIndex = dataIndex
    }

    fun getAttackableCount(): Int = attackableCount

    fun setAttackableCount(attackableCount: Int) {
        this.attackableCount = attackableCount
    }

    fun getEnableDelay(): Int = enableDelay

    fun setEnableDelay(enableDelay: Int) {
        this.enableDelay = enableDelay
    }

    fun getCreateDelay(): Int = createDelay

    fun setCreateDelay(createDelay: Int) {
        this.createDelay = createDelay
    }

    fun getExpire(): Int = expire

    fun setExpire(expire: Int) {
        this.expire = expire
    }

    fun getRotate(): Int = rotate

    fun setRotate(rotate: Int) {
        this.rotate = rotate
    }

    fun getGroupEvent(): Int = groupEvent

    fun setGroupEvent(groupEvent: Int) {
        this.groupEvent = groupEvent
    }

    fun getFirstAngleRange(): Int = firstAngleRange

    fun setFirstAngleRange(firstAngleRange: Int) {
        this.firstAngleRange = firstAngleRange
    }

    fun getFirstAngleStart(): Int = firstAngleStart

    fun setFirstAngleStart(firstAngleStart: Int) {
        this.firstAngleStart = firstAngleStart
    }

    fun getPosition(): Position = position

    fun setPosition(position: Position) {
        this.position = position
    }

    fun getCustomList(): MutableList<Int> = customList

    fun setCustomList(customList: MutableList<Int>) {
        this.customList = customList
    }

    fun addCustom(custom: Int) {
        getCustomList().add(custom)
    }

    fun getExtraPosList(): MutableList<Position> = extraPosList

    fun setExtraPosList(extraPosList: MutableList<Position>) {
        this.extraPosList = extraPosList
    }

    fun addExtraPos(position: Position) {
        getExtraPosList().add(position)
    }

    fun getCollisionCheck(): Int = collisionCheck

    fun setCollisionCheck(collisionCheck: Int) {
        this.collisionCheck = collisionCheck
    }

    fun isLocalOnly(): Boolean = localOnly

    fun setLocalOnly(localOnly: Boolean) {
        this.localOnly = localOnly
    }

    fun readSecondAtomInfo(atomNode: WzObject<*, *>) {
        setAttackableCount(prop(atomNode.getChild("attackableCount", 1)).getIntValue())
        setDataIndex(prop(atomNode.getChild("dataIndex", 0)).getIntValue())
        setCreateDelay(prop(atomNode.getChild("createDelay", 0)).getIntValue())
        setEnableDelay(prop(atomNode.getChild("enableDelay", 0)).getIntValue())
        setExpire(prop(atomNode.getChild("expire", 0)).getIntValue())
        if (atomNode.getChild("pos") != null) {
            setPosition(Position(point(atomNode.getChild("pos")).getValue()!!))
        }
        setRotate(prop(atomNode.getChild("rotate", 0)).getIntValue())
        setGroupEvent(prop(atomNode.getChild("groupEvent", 0)).getIntValue())
        setFirstAngleRange(prop(atomNode.getChild("firstAngleRange", 0)).getIntValue())
        setFirstAngleStart(prop(atomNode.getChild("firstAngleStart", 0)).getIntValue())
        setCollisionCheck(prop(atomNode.getChild("collisionCheck", 0)).getIntValue())
        setLocalOnly(prop(atomNode.getChild("localOnly", 0)).getIntValue() == 1)

        // custom
        val customNode = atomNode.getChild("custom")
        if (customNode != null) {
            for (custom in kids(node(customNode))) {
                addCustom(prop(custom).getIntValue())
            }
        }

        // extraPos
        val extraPosNode = atomNode.getChild("extraPos")
        if (extraPosNode != null) {
            for (extraPos in kids(node(extraPosNode))) {
                addExtraPos(Position(point(extraPos).getValue()!!))
            }
        }
    }

    @Throws(IOException::class)
    fun read(raf: RandomAccessFile) {
        setAttackableCount(raf.readInt())
        setDataIndex(raf.readInt())
        setCreateDelay(raf.readInt())
        setEnableDelay(raf.readInt())
        setExpire(raf.readInt())
        setPosition(Position(raf.readInt(), raf.readInt()))
        setRotate(raf.readInt())
        setGroupEvent(raf.readInt())
        setFirstAngleRange(raf.readInt())
        setFirstAngleStart(raf.readInt())
        setLocalOnly(raf.readBoolean())
        setCollisionCheck(raf.readInt())

        // custom
        var size = raf.readShort().toInt()
        for (i in 0 until size) {
            addCustom(raf.readInt())
        }

        // extraPos
        size = raf.readShort().toInt()
        for (i in 0 until size) {
            addExtraPos(Position(raf.readInt(), raf.readInt()))
        }
    }

    @Throws(IOException::class)
    fun write(raf: RandomAccessFile) {
        raf.writeInt(getAttackableCount())
        raf.writeInt(getDataIndex())
        raf.writeInt(getCreateDelay())
        raf.writeInt(getEnableDelay())
        raf.writeInt(getExpire())
        raf.writeInt(getPosition().x)
        raf.writeInt(getPosition().y)
        raf.writeInt(getRotate())
        raf.writeInt(getGroupEvent())
        raf.writeInt(getFirstAngleRange())
        raf.writeInt(getFirstAngleStart())
        raf.writeBoolean(isLocalOnly())
        raf.writeInt(getCollisionCheck())

        // custom
        raf.writeShort(getCustomList().size)
        for (custom in getCustomList()) {
            raf.writeInt(custom)
        }

        // extraPos
        raf.writeShort(getExtraPosList().size)
        for (position in getExtraPosList()) {
            raf.writeInt(position.x)
            raf.writeInt(position.y)
        }
    }

    companion object {
        /**
         * The Java cast the raw child to `WzProperty` in a dozen places. A `WzObject<*, *>`'s child is star
         * projected, so the cast has to happen somewhere; these two helpers are that cast, and they fail the same way
         * the Java's did (a ClassCastException) on a node of the wrong kind.
         */
        @Suppress("UNCHECKED_CAST")
        private fun prop(o: Any?): WzProperty<*> = o as WzProperty<*>

        @Suppress("UNCHECKED_CAST")
        private fun point(o: Any?): WzProperty<Point> = o as WzProperty<Point>

        @Suppress("UNCHECKED_CAST")
        private fun node(o: Any?): WzObject<*, *> = o as WzObject<*, *>

        /** The children of a node, cast once the way the Java's `WzObject<?, ?>` loop did. */
        private fun kids(o: WzObject<*, *>): List<WzObject<*, *>> {
            val res = ArrayList<WzObject<*, *>>()
            for (child in o) {
                if (child is WzObject<*, *>) {
                    res.add(child)
                }
            }
            return res
        }
    }
}
