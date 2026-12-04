package net.swordie.orm.loader

import net.swordie.ms.util.Util
import java.lang.reflect.Field
import java.lang.reflect.Method
import javax.persistence.CascadeType
import javax.persistence.CollectionTable
import javax.persistence.Column
import javax.persistence.Convert
import javax.persistence.Enumerated
import javax.persistence.EnumType
import javax.persistence.FetchType
import javax.persistence.GeneratedValue
import javax.persistence.Id
import javax.persistence.JoinColumn
import javax.persistence.JoinTable
import javax.persistence.MapKeyColumn
import javax.persistence.ManyToMany
import javax.persistence.ManyToOne
import javax.persistence.OneToMany
import javax.persistence.OneToOne

/**
 * One mapped field of an entity: its column, its accessors and the relation it takes part in.
 *
 * ManyToOne and ManyToMany are not mapped and throw, as they always have.
 */
class EntityField(
    private val entity: EntityHolder,
    private val field: Field,
    private val loader: Loader,
) {

    private val clazz: Class<*> = field.type
    private val name: String = field.name
    private var cascadeTypes: Set<CascadeType>
    private var orphanRemoval = false
    private var fetchType: FetchType? = null
    private var columnName: String? = null
    private var selfHandled = true // self-managed ID
    private var primitive = true

    private var fkToOtherTableName: String? = null // onetoone mapping (we have the id)
    private var otherTableFk: String? = null // onetomany (other table has id)
    private var foreign = false
    private var keyColumnName: String? = null
    private var otherTable: String? = null
    private var setter: Method? = null
    private var getter: Method? = null
    private var enumType: EnumType? = null

    init {
        setColumnName(name)
        cascadeTypes = LinkedHashSet()
    }

    fun getField(): Field = field

    fun getColumnName(): String? = columnName

    fun init() {
        val field = getField()

        var fieldName = field.name
        fieldName = fieldName.substring(0, 1).uppercase() + fieldName.substring(1)

        val setterName = "set" + fieldName
        setSetter(getEntity().getSetterByName(setterName))

        val getterName = "get" + fieldName
        setGetter(getEntity().getGetterByName(getterName))

        if (field.getAnnotation(Id::class.java) != null) {
            handleId(field.getAnnotation(Id::class.java))
        }

        if (field.getAnnotation(OneToOne::class.java) != null) {
            handleOneToOne(field.getAnnotation(OneToOne::class.java))
        }

        if (field.getAnnotation(OneToMany::class.java) != null) {
            handleOneToMany(field.getAnnotation(OneToMany::class.java))
        }

        if (field.getAnnotation(ManyToOne::class.java) != null) {
            handleManyToOne(field.getAnnotation(ManyToOne::class.java))
        }

        if (field.getAnnotation(ManyToMany::class.java) != null) {
            handleManyToMany(field.getAnnotation(ManyToMany::class.java))
        }

        if (field.getAnnotation(Column::class.java) != null) {
            handleColumn(field.getAnnotation(Column::class.java))
        }

        if (field.getAnnotation(GeneratedValue::class.java) != null) {
            handleGeneratedValue(field.getAnnotation(GeneratedValue::class.java))
        }

        if (field.getAnnotation(Convert::class.java) != null) {
            handleConvert(field.getAnnotation(Convert::class.java))
        }

        if (field.getAnnotation(MapKeyColumn::class.java) != null) {
//            handleMapKeyColumn(field.getAnnotation(MapKeyColumn.class));
        }

        if (field.getAnnotation(Enumerated::class.java) != null) {
            handleEnumerated(field.getAnnotation(Enumerated::class.java))
        }

        setPrimitive(Util.isPrimitiveTypeForDB(clazz))
    }

    private fun handleEnumerated(annotation: Enumerated) {
        val enumType = annotation.value
        setEnumType(enumType)
    }

    private fun handleMapKeyColumn(annotation: MapKeyColumn) {
        // @Column = columnName
        val keyColumnName = annotation.name
        val collectionTable = getField().getAnnotation(CollectionTable::class.java)
        val otherTable = collectionTable.name
        val otherTableFk = collectionTable.joinColumns[0].name

        setKeyColumnName(keyColumnName)
        setOtherTable(otherTable)
        setOtherTableFk(otherTableFk)
        setForeign(true)
    }

    private fun handleManyToOne(annotation: ManyToOne) {
        throw UnsupportedOperationException("ManyToOne")
    }

    private fun handleManyToMany(annotation: ManyToMany) {
        throw UnsupportedOperationException("ManyToMany")
    }

    private fun handleColumn(annotation: Column) {
        setColumnName(annotation.name)
    }

    private fun handleGeneratedValue(annotation: GeneratedValue) {
        setSelfHandled(false)
    }

    private fun handleConvert(annotation: Convert) {
    }

    private fun handleOneToMany(annotation: OneToMany) {
        val cascadeTypes = annotation.cascade
        setCascadeTypes(LinkedHashSet(Util.makeSet(*cascadeTypes)))

        val joinTable = getField().getAnnotation(JoinTable::class.java)
        if (joinTable != null) {
            setOtherTableFk(joinTable.name)
        } else {
            setOtherTableFk(getClazz().simpleName + "_fk")
        }
        setForeign(true)
    }

    private fun handleOneToOne(annotation: OneToOne) {
        val cascadeTypes = annotation.cascade
        setCascadeTypes(LinkedHashSet(Util.makeSet(*cascadeTypes)))

        val joinTable = getField().getAnnotation(JoinColumn::class.java)
        var name = getClazz().simpleName + "_id"
        if (joinTable != null) {
            name = joinTable.name
        }
        setColumnName(name)
        setFkToOtherTableName(name)
    }

    private fun handleId(annotation: Id) {
        getEntity().addPrimaryKey(this)
    }

    fun getEntity(): EntityHolder = entity

    fun setPrimitive(primitive: Boolean) {
        this.primitive = primitive
    }

    fun isPrimitive(): Boolean = primitive

    fun getFkToOtherTableName(): String? = fkToOtherTableName

    fun setFkToOtherTableName(fkToOtherTableName: String?) {
        this.fkToOtherTableName = fkToOtherTableName
    }

    fun getOtherTableFk(): String? = otherTableFk

    fun setOtherTableFk(otherTableFk: String?) {
        this.otherTableFk = otherTableFk
    }

    private fun setColumnName(columnName: String?) {
        this.columnName = columnName
    }

    fun setSelfHandled(selfHandled: Boolean) {
        this.selfHandled = selfHandled
    }

    fun getCascadeTypes(): Set<CascadeType> = cascadeTypes

    fun setCascadeTypes(cascadeTypes: Set<CascadeType>) {
        this.cascadeTypes = cascadeTypes
    }

    fun isOrphanRemoval(): Boolean = orphanRemoval

    fun setOrphanRemoval(orphanRemoval: Boolean) {
        this.orphanRemoval = orphanRemoval
    }

    fun getFetchType(): FetchType? = fetchType

    fun setFetchType(fetchType: FetchType?) {
        this.fetchType = fetchType
    }

    fun getClazz(): Class<*> = clazz

    override fun toString(): String {
        return "EntityField{" +
            "name='" + name + '\'' +
            ", clazz=" + clazz +
            '}'
    }

    fun isEagerFetch(): Boolean = fetchType == FetchType.EAGER

    fun setForeign(foreign: Boolean) {
        this.foreign = foreign
    }

    fun isForeign(): Boolean = foreign

    fun setKeyColumnName(keyColumnName: String?) {
        this.keyColumnName = keyColumnName
    }

    fun getKeyColumnName(): String? = keyColumnName

    fun setOtherTable(otherTable: String?) {
        this.otherTable = otherTable
    }

    fun getOtherTable(): String? = otherTable

    fun getSetter(): Method? = setter

    fun setSetter(setter: Method?) {
        this.setter = setter
    }

    fun setGetter(getter: Method?) {
        this.getter = getter
    }

    fun getGetter(): Method? = getter

    fun load(entityHolder: EntityHolder): Any? {
        return if (isForeign()) {
            if (getKeyColumnName() != null) {
                loadMap(entityHolder)
            } else {
                loadCollection(entityHolder)
            }
        } else if (getEnumType() == null) {
            loadEntity(entityHolder)
        } else {
            loadEnum(entityHolder)
        }
    }

    private fun loadEnum(entityHolder: EntityHolder): Any? {
        val enumType = getEnumType()
        return null
    }

    private fun loadEntity(entityHolder: EntityHolder): Any? {
        val entityLoader = loader.getEntityHolder(getClazz())
        return null
    }

    private fun loadCollection(entityHolder: EntityHolder): Any? {
        return null
    }

    private fun loadMap(entityHolder: EntityHolder): Any? {
        return null
    }

    fun setEnumType(enumType: EnumType?) {
        this.enumType = enumType
    }

    fun getEnumType(): EnumType? = enumType
}
