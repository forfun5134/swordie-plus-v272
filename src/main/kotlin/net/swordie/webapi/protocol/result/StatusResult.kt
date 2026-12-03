package net.swordie.webapi.protocol.result

import com.fasterxml.jackson.annotation.JsonProperty

class StatusResult {

    @JsonProperty("Playercount")
    @JvmField
    var playerCount: Int = 0

    @JsonProperty("StartTime")
    @JvmField
    var startTime: String? = null

    @JsonProperty("Version")
    @JvmField
    var version: String? = null

    @JsonProperty("IsShutdown")
    @JvmField
    var isShutdown: Boolean = false

    @JsonProperty("RemainingMin")
    @JvmField
    var remainingMin: Int = 0

    @JsonProperty("ShutdownMin")
    @JvmField
    var shutdownMin: Int = 0
}
