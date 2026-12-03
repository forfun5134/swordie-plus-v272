package net.swordie.orm.strategies

class IntegerMapperStrategy : DataTypeMapperStrategy<Int> {

    override fun save(obj: Int) {
    }

    override fun get(name: String): Int? = null
}
