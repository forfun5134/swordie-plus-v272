package net.swordie.webapi.protocol.request

import jakarta.ws.rs.BadRequestException
import net.swordie.ms.util.Util

class TradeLogRequest() : ValidatedApiRequest() {

    private var isUsername: Boolean = false

    private var byAccount: Boolean = false

    private var name: String? = null

    constructor(isUsername: Boolean, byAccount: Boolean, name: String?) : this() {
        this.isUsername = isUsername
        this.byAccount = byAccount
        this.name = name
    }

    override fun validate() {
        if (Util.isNullOrEmpty(name)) {
            throw BadRequestException("Name cannot be empty.")
        }
    }

    fun isUsername(): Boolean = isUsername

    fun setUsername(username: Boolean) {
        isUsername = username
    }

    fun isByAccount(): Boolean = byAccount

    fun setByAccount(byAccount: Boolean) {
        this.byAccount = byAccount
    }

    fun getName(): String? = name

    fun setName(name: String?) {
        this.name = name
    }
}
