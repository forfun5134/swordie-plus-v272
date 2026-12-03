package net.swordie.webapi.protocol.request

import jakarta.ws.rs.BadRequestException
import net.swordie.ms.util.UserUtil

class ChangePasswordRequest : ValidatedApiRequest() {

    @JvmField
    var currentPassword: String? = null

    @JvmField
    var newPassword: String? = null

    override fun validate() {
        if (currentPassword == null || currentPassword == "") {
            throw BadRequestException("Enter your current password.")
        }
        if (newPassword == null || newPassword == "") {
            throw BadRequestException("Enter a new password.")
        }

        if (!UserUtil.isValidPassword(newPassword)) {
            throw BadRequestException("The new password must be at least 6 characters.")
        }
    }
}
