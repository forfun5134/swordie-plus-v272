package net.swordie.ms.handlers.executors

import net.swordie.ms.util.Util

class DebuggableRunnable(
    private val runnable: Runnable,
    stackframePositionForDebug: Int,
) : Runnable {

    private val initiator: String = Util.getCallerMethod(stackframePositionForDebug)

    override fun run() {
        runnable.run()
    }

    override fun toString(): String {
        return "DebuggableRunnable{" +
            "initiator='" + initiator + '\'' +
            '}'
    }
}
