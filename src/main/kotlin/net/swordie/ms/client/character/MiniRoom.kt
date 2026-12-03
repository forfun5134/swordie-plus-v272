package net.swordie.ms.client.character

import net.swordie.ms.connection.OutPacket

/**
 * Created on 3/18/2018.
 */
class MiniRoom {

    private var type: Byte = 0

    private var ID: Int = 0

    private var miniRoomTitle: String? = null

    private var aPrivate: Boolean = false

    private var gameKind: Int = 0

    private var curUsers: Int = 0

    private var maxUsers: Int = 0

    private var gameOn: Boolean = false

    private var ADBoardRemote: Boolean = false

    private var msg: String? = null

    fun setType(type: Byte) {
        this.type = type
    }

    fun setID(ID: Int) {
        this.ID = ID
    }

    fun setMiniRoomTitle(miniRoomTitle: String?) {
        this.miniRoomTitle = miniRoomTitle
    }

    fun setPrivate(aPrivate: Boolean) {
        this.aPrivate = aPrivate
    }

    fun setGameKind(gameKind: Int) {
        this.gameKind = gameKind
    }

    fun setCurUsers(curUsers: Int) {
        this.curUsers = curUsers
    }

    fun setMaxUsers(maxUsers: Int) {
        this.maxUsers = maxUsers
    }

    fun setGameOn(gameOn: Boolean) {
        this.gameOn = gameOn
    }

    fun setADBoardRemote(ADBoardRemote: Boolean) {
        this.ADBoardRemote = ADBoardRemote
    }

    fun setMsg(msg: String?) {
        this.msg = msg
    }

    fun getType(): Byte = type

    fun getID(): Int = ID

    fun getMiniRoomTitle(): String? = miniRoomTitle

    fun isPrivate(): Boolean = aPrivate

    fun getGameKind(): Int = gameKind

    fun getCurUsers(): Int = curUsers

    fun getMaxUsers(): Int = maxUsers

    fun isGameOn(): Boolean = gameOn

    fun isADBoardRemote(): Boolean = ADBoardRemote

    fun getMsg(): String? = msg

    fun encode(outPacket: OutPacket) {
        outPacket.encodeInt(getID())
        outPacket.encodeString(getMiniRoomTitle())
        outPacket.encodeByte(isPrivate())
        outPacket.encodeByte(getGameKind())
        outPacket.encodeByte(getCurUsers())
        outPacket.encodeByte(getMaxUsers())
        outPacket.encodeByte(isGameOn())
    }
}
