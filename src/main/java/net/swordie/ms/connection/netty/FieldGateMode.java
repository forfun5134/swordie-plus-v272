package net.swordie.ms.connection.netty;

import net.swordie.ms.ServerSettings;

/**
 * What the field packet gate does with a packet that isn't on the allow lists: LOG sends it and warns once per opcode
 * and connection, HOLD drops it. test.fieldGateMode sets it (default log); the system property swordie.fieldGateMode or
 * the variable SWORDIE_FIELD_GATE_MODE wins over the properties value, so a private server can stay on hold without
 * touching server.properties.
 */
public final class FieldGateMode {

    public static final String SETTING = "test.fieldGateMode";
    public static final String SYSTEM_PROPERTY = "swordie.fieldGateMode";
    public static final String ENV_VARIABLE = "SWORDIE_FIELD_GATE_MODE";

    private static volatile boolean hold = resolveHold(System.getProperty(SYSTEM_PROPERTY),
            System.getenv(ENV_VARIABLE), ServerSettings.getString(SETTING, "log"));

    private FieldGateMode() {
    }

    /** True when unlisted packets are held back; the first of property, variable and file value that is set wins. */
    public static boolean resolveHold(String sysProp, String env, String fileValue) {
        for (String v : new String[] {sysProp, env, fileValue}) {
            if (v != null && !v.isBlank()) {
                return "hold".equalsIgnoreCase(v.trim());
            }
        }
        return false;
    }

    public static boolean isHold() {
        return hold;
    }

    /** For tests: sets the mode until the next call. */
    public static void setHold(boolean value) {
        hold = value;
    }
}
