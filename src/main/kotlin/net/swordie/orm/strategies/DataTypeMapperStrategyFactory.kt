package net.swordie.orm.strategies

import net.swordie.orm.exception.UnknownMapperException

object DataTypeMapperStrategyFactory {

    private val strategies: MutableMap<Class<*>, DataTypeMapperStrategy<*>> = HashMap<Class<*>, DataTypeMapperStrategy<*>>().apply {
        put(Integer::class.java, IntegerMapperStrategy())
    }

    fun build(clazz: Class<*>): DataTypeMapperStrategy<*> =
        strategies[clazz] ?: throw UnknownMapperException("Could not determine mapper for type $clazz")
}
