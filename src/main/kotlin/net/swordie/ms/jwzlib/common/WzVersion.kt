package net.swordie.ms.jwzlib.common

/**
 * The client version a .wz key is derived for; only [WzTool.getIvByVersion] uses it.
 *
 * @author Brenterino
 */
enum class WzVersion {
    GMS,
    EMS,
    BMS,
}
