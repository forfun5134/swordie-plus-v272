package net.swordie.webapi.protocol.request

import jakarta.ws.rs.BadRequestException

class ResetRequest : ValidatedApiRequest() {

    @JvmField
    var username: String? = null

    override fun validate() {
        if (username == null || username == "") {
            throw BadRequestException("Missing username.")
        }
    }
}
