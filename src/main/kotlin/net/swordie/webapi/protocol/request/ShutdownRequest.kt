package net.swordie.webapi.protocol.request

class ShutdownRequest {
    @JvmField
    var minutes: Int = 0

    @JvmField
    var message: String? = null
}
