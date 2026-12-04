// Signature-only stand-ins for the Kotlin helpers the webapi packages call.
//
// `UserUtil` reads `ServerHooks`, and `ServerHooks` reaches the whole game tree (Character, Field, the script and
// world packages), so compiling the real file would drag every one of those into this check. `Util` is the same
// story. Both are already Kotlin and already compiled by the build; all this check needs is their signatures.
//
// Keep this in step with src/main/kotlin/net/swordie/ms/util/{UserUtil,Util}.kt and
// src/main/kotlin/net/swordie/ms/ServerConstants.kt: a signature that drifts shows up as an error at the call site,
// which is the point.
package net.swordie.ms.util

object UserUtil {
    const val MIN_NAME_LENGTH: Int = 4
    const val MAX_NAME_LENGTH: Int = 20
    const val MIN_PASSWORD_LENGTH: Int = 6
    const val MAX_PASSWORD_BYTES: Int = 72
    const val MIN_PIC_LENGTH: Int = 6
    const val MAX_PIC_LENGTH: Int = 16

    fun usernameProblem(username: String?): String? = null
    fun isValidUsername(username: String?): Boolean = true
    fun isValidPassword(password: String?): Boolean = true
    fun isValidEmail(email: String?): Boolean = true
    fun optionalEmail(email: String?): String? = null
    fun isValidPic(newPic: String?): Boolean = true
}

object Util {
    fun isNullOrEmpty(str: String?): Boolean = str.isNullOrEmpty()

    /** A random number from [startIn] up to (not including) [endIn]; the bounds are swapped if reversed. */
    fun getRandom(startIn: Int, endIn: Int): Int = 0

    /** A random number from 0 up to and including [inclBound]. */
    fun getRandom(inclBound: Int): Int = 0

    fun succeedProp(chance: Int, max: Int): Boolean = false

    fun succeedProp(chance: Int): Boolean = false
}
