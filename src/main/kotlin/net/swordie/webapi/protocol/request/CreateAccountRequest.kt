package net.swordie.webapi.protocol.request

import jakarta.ws.rs.BadRequestException
import net.swordie.ms.client.User
import net.swordie.ms.util.UserUtil
import net.swordie.orm.dao.SworDaoFactory
import net.swordie.orm.dao.UserDao
import net.swordie.webapi.modules.UserModule

class CreateAccountRequest : ValidatedApiRequest() {

    @JvmField
    var username: String? = null

    @JvmField
    var password: String? = null

    @JvmField
    var email: String? = null

    @JvmField
    var robotkey: String? = null

    override fun validate() {
        val nameProblem = UserUtil.usernameProblem(username)
        if (nameProblem != null) {
            throw BadRequestException(nameProblem)
        }

        if (userDao.getByName(username) != null) {
            throw BadRequestException("Username already taken.")
        }

        if (!UserUtil.isValidPassword(password)) {
            throw BadRequestException(
                "Passwords are " + UserUtil.MIN_PASSWORD_LENGTH + " characters or more (up to "
                        + UserUtil.MAX_PASSWORD_BYTES + ").",
            )
        }

        email = UserUtil.optionalEmail(email)
        if (email != null && !UserUtil.isValidEmail(email)) {
            throw BadRequestException("That is an invalid email.")
        }

        if (email != null && userDao.getByEmail(email) != null) {
            throw BadRequestException("This email is already in use.")
        }

        if (robotkey != null && !UserModule.isValidRobotKey(robotkey)) {
            throw BadRequestException("Invalid or expired robot test.")
        }
    }

    companion object {
        private val userDao: UserDao = SworDaoFactory.getByClass(User::class.java) as UserDao
    }
}
