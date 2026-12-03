package net.swordie.orm.exception

/** Thrown when no [net.swordie.orm.strategies.DataTypeMapperStrategy] is registered for a type. */
class UnknownMapperException(message: String?) : RuntimeException(message)
