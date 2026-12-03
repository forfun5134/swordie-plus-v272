package net.swordie.webapi.protocol.result

import org.json.JSONObject

abstract class AbstractApiResult {

    abstract fun toJson(): JSONObject
}
