package net.swordie.ms.handlers.executors

import net.swordie.ms.util.Util
import java.util.concurrent.Callable

class DebuggableCallable<V>(
    private val callable: Callable<V>,
    stackframePositionForDebug: Int,
) : Callable<V> {

    private val initiator: String = Util.getCallerMethod(stackframePositionForDebug)

    override fun call(): V {
        return callable.call()
    }

    fun getCallable(): Callable<V> = callable

    override fun toString(): String {
        return "DebuggableCallable{" +
            "initiator='" + initiator + '\'' +
            '}'
    }
}
