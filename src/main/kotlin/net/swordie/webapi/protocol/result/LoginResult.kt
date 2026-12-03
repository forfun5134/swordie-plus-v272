package net.swordie.webapi.protocol.result

import net.swordie.ms.ServerConstants
import net.swordie.ms.client.User
import net.swordie.webapi.dto.UserDto

class LoginResult {

    @JvmField
    var token: String? = null

    @JvmField
    var user: UserDto? = null

    @JvmField
    var version: Int = ServerConstants.VERSION.toInt()

    @JvmField
    var minorVersion: String? = ServerConstants.MINOR_VERSION

    /** the setup's admin account still has its setup password (admin / admin): the launcher asks to change it */
    @JvmField
    var defaultPassword: Boolean = false

    constructor()

    constructor(token: ByteArray?, user: User?) {
        this.token = String(token!!)
        this.user = UserDto.fromUser(user)
    }
}
