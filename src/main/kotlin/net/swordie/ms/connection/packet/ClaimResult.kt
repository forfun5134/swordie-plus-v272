package net.swordie.ms.connection.packet

import net.swordie.ms.connection.OutPacket
import net.swordie.ms.handlers.header.OutHeader

/** CLAIM_RESULT (272 0x146029260): the answer to a player report, one StringPool message per result. */
class ClaimResult private constructor(private val type: Type, private val perDay: Int, private val usedToday: Int) {

    enum class Type(private val v: Int) {
        REGISTERED(2),
        REPORTED_BY_USER(3),
        TRY_LATER(0x41),
        CHECK_NAME(0x42),
        CANNOT_CONNECT(0x43),
        LIMIT_EXCEEDED(0x44),
        OUTSIDE_HOURS(0x46),
        OTHER_CHANNEL(0x47),
        FALSE_REPORT_BAN(0x48),
        CANNOT_REPORT_SELF(0x49);

        fun getVal(): Int = v
    }

    fun encode(out: OutPacket) {
        out.encodeByte(type.getVal())
        if (type == Type.REGISTERED) {
            out.encodeByte(0)
            out.encodeInt(perDay)
            out.encodeInt(usedToday)
        }
    }

    companion object {
        /** "Report successful. You can make %d more report(s) today." with perDay - usedToday. */
        @JvmStatic
        fun registered(perDay: Int, usedToday: Int): ClaimResult = ClaimResult(Type.REGISTERED, perDay, usedToday)

        @JvmStatic
        fun of(type: Type): ClaimResult = ClaimResult(type, 0, 0)

        @JvmStatic
        fun packet(result: ClaimResult): OutPacket {
            val out = OutPacket(OutHeader.CLAIM_RESULT)
            result.encode(out)
            return out
        }
    }
}
