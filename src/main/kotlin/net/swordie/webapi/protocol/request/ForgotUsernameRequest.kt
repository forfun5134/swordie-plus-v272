package net.swordie.webapi.protocol.request

import jakarta.ws.rs.BadRequestException
import net.swordie.ms.util.Util

class ForgotUsernameRequest : ValidatedApiRequest() {

    @JvmField
    var email: String? = null

    override fun validate() {
        if (email == null || Util.isNullOrEmpty(email)) {
            throw BadRequestException("Missing email.")
        }
    }
}
