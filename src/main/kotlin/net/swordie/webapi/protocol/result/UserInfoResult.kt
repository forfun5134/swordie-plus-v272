package net.swordie.webapi.protocol.result

@JvmRecord
data class UserInfoResult(val username: String?, val charInfo: List<CharInfoRecord?>?)
