package net.swordie.webapi.dto

import net.swordie.ms.client.User
import net.swordie.ms.enums.AccountType

class UserDto {

    private var id: Int = 0
    private var username: String? = null
    private var email: String? = null
    private var accountType: AccountType? = null

    fun getUsername(): String? = username

    fun setUsername(username: String?) {
        this.username = username
    }

    fun getId(): Int = id

    fun setId(id: Int) {
        this.id = id
    }

    fun getEmail(): String? = email

    fun setEmail(email: String?) {
        this.email = email
    }

    fun getAccountType(): AccountType? = accountType

    fun setAccountType(accountType: AccountType?) {
        this.accountType = accountType
    }

    companion object {

        @JvmStatic
        fun fromUser(user: User): UserDto {
            val dto = UserDto()

            dto.setId(user.id)
            dto.setUsername(user.name)
            dto.setEmail(getHiddenEmail(user.email))
            dto.setAccountType(user.accountType)

            return dto
        }

        @JvmStatic
        fun getHiddenEmail(email: String?): String? {
            if (email == null) {
                return null
            }

            val split = email.split("@", limit = 2)
            var firstPart = split[0]
            val secondPart = split[1]

            val len = firstPart.length
            if (len > 2) {
                firstPart = firstPart.substring(0, 2)
                for (i in 0 until len) {
                    firstPart += '*'
                }
            }

            return "$firstPart@$secondPart"
        }
    }
}
