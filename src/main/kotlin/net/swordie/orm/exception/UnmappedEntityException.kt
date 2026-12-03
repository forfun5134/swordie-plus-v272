package net.swordie.orm.exception

/** Thrown when an entity has no database mapping. */
class UnmappedEntityException(message: String?) : RuntimeException(message)
