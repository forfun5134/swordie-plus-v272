package net.swordie.orm.strategies

/** Reads and writes one column type; [T] is the Java-side type of the value. */
interface DataTypeMapperStrategy<T> {

    fun save(obj: T)

    fun get(name: String): T?
}
