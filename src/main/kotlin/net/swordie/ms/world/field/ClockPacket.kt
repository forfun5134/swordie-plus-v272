package net.swordie.ms.world.field

import net.swordie.ms.connection.OutPacket
import net.swordie.ms.enums.ClockType
import net.swordie.ms.util.Util

/**
 * One clock change of a field: the client reads the type as a byte and then only the ints that type carries, so each
 * factory fills just the arguments its type encodes.
 */
class ClockPacket private constructor(private var clockType: ClockType?) {

    private var arg1: Int = 0
    private var arg2: Int = 0
    private var arg3: Int = 0
    private var arg4: Int = 0
    private var bool: Boolean = false
    private var startTime: Long = 0L

    private constructor(clockType: ClockType, arg1: Int) : this(clockType) {
        this.startTime = Util.getCurrentTimeLong()
        this.arg1 = arg1
    }

    private constructor(clockType: ClockType, arg1: Int, arg2: Int) : this(clockType) {
        this.startTime = Util.getCurrentTimeLong()
        this.arg1 = arg1
        this.arg2 = arg2
    }

    private constructor(clockType: ClockType, arg1: Int, arg2: Int, arg3: Int) : this(clockType) {
        this.startTime = Util.getCurrentTimeLong()
        this.arg1 = arg1
        this.arg2 = arg2
        this.arg3 = arg3
    }

    fun getStartTime(): Long = startTime

    fun getCurDuration(): Long = Util.getCurrentTimeLong() - startTime

    fun getClockType(): ClockType? = clockType

    fun encode(outPacket: OutPacket) {
        outPacket.encodeByte(clockType!!.getVal())
        when (clockType) {
            ClockType.EventTimer -> outPacket.encodeInt(arg1)

            ClockType.HMSClock -> {
                outPacket.encodeByte(arg1)
                outPacket.encodeByte(arg2)
                outPacket.encodeByte(arg3)
            }

            ClockType.SecondsClock -> outPacket.encodeInt(arg1)

            // v265 type 3 reads byte, int
            ClockType.FromDefault -> {
                outPacket.encodeByte(arg1)
                outPacket.encodeInt(arg2)
            }

            ClockType.TimerGauge -> {
                outPacket.encodeInt(arg1)
                outPacket.encodeInt(arg2)
            }

            ClockType.ShiftTimer -> {
                outPacket.encodeByte(bool)
                outPacket.encodeInt(arg1)
            }

            ClockType.StopWatch -> outPacket.encodeInt(arg1)

            ClockType.PauseTimer -> {
                outPacket.encodeByte(bool)
                outPacket.encodeInt(arg1)
                outPacket.encodeInt(arg2)
            }

            ClockType.TimerInfoEx -> {
                outPacket.encodeInt(arg1)
                outPacket.encodeInt(arg2)
            }

            ClockType.WithoutField -> {
                outPacket.encodeByte(bool)
                outPacket.encodeInt(arg1)
            }

            ClockType.ElapsedTimer -> {
                outPacket.encodeInt(arg1)
                outPacket.encodeInt(arg2)
                outPacket.encodeInt(arg3)
                outPacket.encodeInt(arg4)
            }

            else -> {
            }
        }
    }

    companion object {
        private const val ELAPSED_TIMER_PREFIX = 0

        @JvmStatic
        fun eventTimer(time: Int): ClockPacket = ClockPacket(ClockType.EventTimer, time)

        @JvmStatic
        fun DojoTimer(maxTime: Int, curTime: Int): ClockPacket = ClockPacket(ClockType.TimerInfoEx, maxTime, curTime)

        @JvmStatic
        fun hmsClock(hour: Byte, minutes: Byte, seconds: Byte): ClockPacket =
            ClockPacket(ClockType.HMSClock, hour.toInt(), minutes.toInt(), seconds.toInt())

        @JvmStatic
        fun secondsClock(seconds: Int): ClockPacket = ClockPacket(ClockType.SecondsClock, seconds)

        @JvmStatic
        fun removeClock(): ClockPacket = ClockPacket(ClockType.SecondsClock, -1)

        @JvmStatic
        fun templateClock(template: Byte): ClockPacket = ClockPacket(ClockType.FromDefault, template.toInt())

        @JvmStatic
        fun timerGauge(current: Int, max: Int): ClockPacket = ClockPacket(ClockType.TimerGauge, max, current)

        @JvmStatic
        fun shiftTimer(left: Boolean, time: Int): ClockPacket =
            ClockPacket(ClockType.ShiftTimer, time).apply { bool = left }

        @JvmStatic
        fun stopWatch(time: Int): ClockPacket = ClockPacket(ClockType.StopWatch, time * 1000)

        @JvmStatic
        fun pauseTimer(paused: Boolean, time: Int): ClockPacket =
            ClockPacket(ClockType.PauseTimer, time).apply { bool = paused }

        /** A pause clock with its second int (GMS v272 Battlesim: 60 when a floor is cleared, 0 when it goes on). */
        @JvmStatic
        fun pauseTimer(paused: Boolean, time: Int, arg2: Int): ClockPacket =
            pauseTimer(paused, time).apply { this.arg2 = arg2 }

        /** The boss fight clock: time since the fight began, and its start and end on the server clock. */
        @JvmStatic
        fun elapsedTimer(elapsedMs: Int, startTick: Int, endTick: Int): ClockPacket =
            ClockPacket(ClockType.ElapsedTimer, ELAPSED_TIMER_PREFIX, elapsedMs, startTick).apply { arg4 = endTick }

        @JvmStatic
        fun withoutField(clear: Boolean, time: Int): ClockPacket =
            ClockPacket(ClockType.WithoutField, time).apply { bool = clear }
    }
}
