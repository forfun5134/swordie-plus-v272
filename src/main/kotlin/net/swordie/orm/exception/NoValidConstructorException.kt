package net.swordie.orm.exception

/** Thrown when a class that should be loadable from the database has no usable constructor. */
class NoValidConstructorException(message: String?) : RuntimeException(message)
