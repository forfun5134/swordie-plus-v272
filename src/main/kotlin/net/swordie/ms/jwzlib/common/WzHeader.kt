package net.swordie.ms.jwzlib.common

/**
 * A .wz file's header: the four fields the reader needs, as the Java's public fields were (Java code assigns them
 * one by one: `h.IDENT = in.readStringByLen(4)`).
 *
 * @author Brenterino
 */
class WzHeader {

    @JvmField
    var IDENT: String? = null

    @JvmField
    var COPYRIGHT: String? = null

    @JvmField
    var FILE_SIZE: Int = -1

    @JvmField
    var FILE_START: Int = -1

    companion object {

        /** The header of a file written by this code (only the pack writer used it). */
        @JvmStatic
        fun getDefault(): WzHeader {
            val h = WzHeader()
            h.IDENT = "PKG1"
            h.COPYRIGHT = "Package file v1.0 Copyright 2002 Wizet, ZMS"
            h.FILE_START = 60
            h.FILE_SIZE = 0
            return h
        }
    }
}
