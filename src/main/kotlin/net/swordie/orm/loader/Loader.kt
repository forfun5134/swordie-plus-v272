package net.swordie.orm.loader

import net.swordie.orm.exception.NoValidConstructorException
import net.swordie.orm.exception.UnmappedEntityException
import org.apache.logging.log4j.LogManager
import javax.persistence.Entity

/** Opens a holder for each entity class the ORM writes, and refuses classes it cannot map. */
class Loader {

    private val entities: MutableMap<Class<*>, EntityHolder> = HashMap()

    fun load(classes: Array<Class<*>>) {
        val start = System.currentTimeMillis()

        for (clazz in classes) {
            initClass(clazz)
            verifyClass(clazz)
        }

        log.info(String.format("Loaded db in %dms. Loaded classes: %d.", System.currentTimeMillis() - start, entities.size))
    }

    private fun initClass(clazz: Class<*>) {
        val entityHolder = EntityHolder(clazz, this)
        entityHolder.init()

        entities[clazz] = entityHolder
    }

    fun getEntityHolder(clazz: Class<*>): EntityHolder {
        entities[clazz]?.let { return it }

        throw UnmappedEntityException("Unmapped entity: " + clazz.name)
    }

    private fun verifyClass(clazz: Class<*>) {
        val annotation = clazz.getAnnotation(Entity::class.java)
        if (annotation == null) {
            throw UnmappedEntityException("Unmapped entity: " + clazz.name)
        }
        try {
            clazz.getConstructor()
        } catch (e: NoSuchMethodException) {
            throw NoValidConstructorException("No constructor found for class " + clazz.name)
        }
    }

    fun getEntityHolders(): Map<Class<*>, EntityHolder> = entities

    companion object {
        private val log = LogManager.getLogger()
    }
}
