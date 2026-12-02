package net.swordie.ms.connection.netty

import net.swordie.ms.ServerSettings

/**
 * What the field packet gate does with a packet that is not on the allow lists: LOG sends it and warns once per
 * opcode and connection, HOLD drops it.
 *
 * `test.fieldGateMode` sets it (default log); the system property `swordie.fieldGateMode` or the variable
 * `SWORDIE_FIELD_GATE_MODE` wins over the properties value, so a private server can stay on hold without touching
 * server.properties.
 */
object FieldGateMode {

    const val SETTING: String = "test.fieldGateMode"
    const val SYSTEM_PROPERTY: String = "swordie.fieldGateMode"
    const val ENV_VARIABLE: String = "SWORDIE_FIELD_GATE_MODE"

    @Volatile
    private var hold: Boolean = resolveHold(
        System.getProperty(SYSTEM_PROPERTY),
        System.getenv(ENV_VARIABLE),
        ServerSettings.getString(SETTING, "log"),
    )

    /** True when unlisted packets are held back; the first of property, variable and file value that is set wins. */
    @JvmStatic
    fun resolveHold(sysProp: String?, env: String?, fileValue: String?): Boolean {
        for (value in listOf(sysProp, env, fileValue)) {
            if (!value.isNullOrBlank()) {
                return value.trim().equals("hold", ignoreCase = true)
            }
        }
        return false
    }

    @JvmStatic
    fun isHold(): Boolean = hold

    /** For tests: sets the mode until the next call. */
    @JvmStatic
    fun setHold(value: Boolean) {
        hold = value
    }
}
