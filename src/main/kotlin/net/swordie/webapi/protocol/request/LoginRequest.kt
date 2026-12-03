package net.swordie.webapi.protocol.request

import jakarta.ws.rs.BadRequestException

class LoginRequest : ValidatedApiRequest() {

    @JvmField
    var username: String? = null

    @JvmField
    var password: String? = null

    /** Set for a game start: the login is for starting the game (refused while the account is in the game). */
    @JvmField
    var game: Boolean = false

    override fun validate() {
        if (username == null || password == null) {
            throw BadRequestException("Missing username/password")
        }
    }
}
