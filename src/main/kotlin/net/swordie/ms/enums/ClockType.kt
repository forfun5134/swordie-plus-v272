package net.swordie.ms.enums

/**
 * Created on 5/31/2018.
 */
enum class ClockType(private val v: Byte) {

    EventTimer(0),
    HMSClock(1),
    SecondsClock(2),
    FromDefault(3),
    TimerGauge(4),
    ShiftTimer(5),
    StopWatch(6),
    PauseTimer(7),
    TimerInfoEx(8),
    WithoutField(9),
    ElapsedTimer(17);

    fun getVal(): Byte = v
}
