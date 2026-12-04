// Signature-only stand-in for the org.json classes the ported code calls.
//
// The real build takes org.json from Maven; the sandbox has none, so only the shapes the call sites use are declared.
// A signature that drifts shows up at the call site.
package org.json

open class JSONException(message: String? = null) : RuntimeException(message)

open class JSONObject {
    constructor()
    constructor(source: String?)
    constructor(map: Map<*, *>?)

    fun put(key: String, value: Any?): JSONObject = this
    fun putOpt(key: String, value: Any?): JSONObject = this
    fun get(key: String): Any? = null
    fun opt(key: String): Any? = null
    fun getString(key: String): String = ""
    fun optString(key: String): String = ""
    fun optString(key: String, fallback: String): String = fallback
    fun getInt(key: String): Int = 0
    fun optInt(key: String): Int = 0
    fun optInt(key: String, fallback: Int): Int = fallback
    fun getLong(key: String): Long = 0L
    fun optLong(key: String): Long = 0L
    fun getBoolean(key: String): Boolean = false
    fun optBoolean(key: String): Boolean = false
    fun getDouble(key: String): Double = 0.0
    fun optDouble(key: String): Double = 0.0
    fun getJSONObject(key: String): JSONObject = JSONObject()
    fun optJSONObject(key: String): JSONObject? = null
    fun getJSONArray(key: String): JSONArray = JSONArray()
    fun optJSONArray(key: String): JSONArray? = null
    fun has(key: String): Boolean = false
    fun isNull(key: String): Boolean = true
    fun remove(key: String): Any? = null
    fun keySet(): MutableSet<String> = LinkedHashSet()
    fun toMap(): MutableMap<String, Any?> = LinkedHashMap()
    fun length(): Int = 0
    fun isEmpty(): Boolean = true
    fun toString(indentFactor: Int): String = "{}"
    override fun toString(): String = "{}"

    companion object {
        @JvmField
        val NULL: Any? = null
    }
}

open class JSONArray {
    constructor()
    constructor(source: String)
    constructor(collection: Collection<*>?)

    fun put(value: Any?): JSONArray = this
    fun get(index: Int): Any? = null
    fun opt(index: Int): Any? = null
    fun getString(index: Int): String = ""
    fun optString(index: Int): String = ""
    fun getInt(index: Int): Int = 0
    fun optInt(index: Int): Int = 0
    fun getLong(index: Int): Long = 0L
    fun optLong(index: Int): Long = 0L
    fun getBoolean(index: Int): Boolean = false
    fun getDouble(index: Int): Double = 0.0
    fun getJSONObject(index: Int): JSONObject = JSONObject()
    fun optJSONObject(index: Int): JSONObject? = null
    fun getJSONArray(index: Int): JSONArray = JSONArray()
    fun length(): Int = 0
    fun isEmpty(): Boolean = true
    override fun toString(): String = "[]"
}
