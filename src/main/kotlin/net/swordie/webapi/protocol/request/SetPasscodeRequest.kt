package net.swordie.webapi.protocol.request

import jakarta.ws.rs.BadRequestException
import net.swordie.ms.util.Util

class SetPasscodeRequest : ValidatedApiRequest() {

    @JvmField
    var requestToken: String? = null

    @JvmField
    var newObj: String? = null

    @JvmField
    var username: String? = null

    override fun validate() {
        if (Util.isNullOrEmpty(username)) {
            throw BadRequestException("Missing username.")
        }

        if (Util.isNullOrEmpty(newObj)) {
            throw BadRequestException("Missing new.")
        }

        if (Util.isNullOrEmpty(requestToken)) {
            throw BadRequestException("Missing token.")
        }
    }
}
