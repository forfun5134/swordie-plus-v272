package net.swordie.webapi.protocol.result

import net.swordie.webapi.dto.UserDto

class GetUserResult(user: UserDto?) {

    private var user: UserDto? = user

    fun getUser(): UserDto? = user

    fun setUser(user: UserDto?) {
        this.user = user
    }
}
