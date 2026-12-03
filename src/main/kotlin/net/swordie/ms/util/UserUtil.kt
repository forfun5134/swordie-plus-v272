package net.swordie.ms.util

import net.swordie.ms.ext.ServerHooks
import java.nio.charset.StandardCharsets
import java.util.regex.Pattern

/**
 * The rules for new logins: name, password, email (optional) and PIC.
 *
 * All static: the web API and the client API call `UserUtil.isValidUsername(...)` directly.
 */
object UserUtil {

    @JvmField
    val MIN_NAME_LENGTH: Int = 4

    @JvmField
    val MAX_NAME_LENGTH: Int = 20

    @JvmField
    val MIN_PASSWORD_LENGTH: Int = 6

    /** BCrypt reads only this many bytes: a longer password would match any other that starts the same. */
    @JvmField
    val MAX_PASSWORD_BYTES: Int = 72

    /** The PIC (second password), as GMS allows it. */
    @JvmField
    val MIN_PIC_LENGTH: Int = 6

    @JvmField
    val MAX_PIC_LENGTH: Int = 16

    private val NAME_CHARS: Pattern = Pattern.compile("[A-Za-z0-9_]+")

    private val emailRegex: Pattern = Pattern.compile(
        "^[\\w!#$%&'*+/=?`{|}~^-]+(?:\\.[\\w!#$%&'*+/=?`{|}~^-]+)*@(?:[a-zA-Z0-9-]+\\.)+[a-zA-Z]{2,6}$"
    )

    /** Why a new login can't have this name, or null when it can. */
    @JvmStatic
    fun usernameProblem(username: String?): String? {
        if (username == null || username.length < MIN_NAME_LENGTH || username.length > MAX_NAME_LENGTH) {
            return "Usernames are $MIN_NAME_LENGTH to $MAX_NAME_LENGTH characters."
        }
        if (!NAME_CHARS.matcher(username).matches()) {
            return "Usernames can only have letters, numbers and _."
        }
        if (ServerHooks.isReservedLoginName(username)) {
            return "That username isn't available."
        }
        return null
    }

    @JvmStatic
    fun isValidUsername(username: String?): Boolean = usernameProblem(username) == null

    @JvmStatic
    fun isValidPassword(password: String?): Boolean =
        password != null && password.length >= MIN_PASSWORD_LENGTH &&
            password.toByteArray(StandardCharsets.UTF_8).size <= MAX_PASSWORD_BYTES

    @JvmStatic
    fun isValidEmail(email: String?): Boolean = email != null && emailRegex.matcher(email).matches()

    /** Email is optional: blank means none. */
    @JvmStatic
    fun optionalEmail(email: String?): String? = if (email.isNullOrBlank()) null else email.trim()

    @JvmStatic
    fun isValidPic(newPic: String?): Boolean =
        newPic != null && newPic.length >= MIN_PIC_LENGTH && newPic.length <= MAX_PIC_LENGTH
}
