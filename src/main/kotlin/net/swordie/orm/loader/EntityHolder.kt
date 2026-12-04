package net.swordie.orm.loader

import org.apache.logging.log4j.LogManager
import java.lang.reflect.Constructor
import java.lang.reflect.Field
import java.lang.reflect.InvocationTargetException
import java.lang.reflect.Method
import java.lang.reflect.Modifier
import java.sql.ResultSet
import java.sql.SQLException
import javax.persistence.Table
import javax.persistence.Transient

class EntityHolder(private val clazz: Class<*>, private val loader: Loader) {

    private val primaryKeyList: MutableList<EntityField> = ArrayList()
    private var tableNameValue: String? = null
    private val entityFieldsList: MutableList<EntityField> = ArrayList()

    private var preparedSelectStatementValue: String? = null
    private var preparedInsertStatementValue: String? = null
    private var preparedUpdateStatementValue: String? = null
    private var preparedDeleteStatementValue: String? = null
    private var constructorValue: Constructor<*>? = null
    private var getters: MutableMap<String, Method>? = null
    private var setters: MutableMap<String, Method>? = null

    fun init() {
        val table = clazz.getAnnotation(Table::class.java)
        if (table != null) {
            setTableName(table.name)
        } else {
            setTableName(clazz.simpleName + "s")
        }
        initFields()
    }

    fun initFields() {
        for (field: Field in clazz.declaredFields) {
            initField(field)
        }
        if (getPrimaryKey().isEmpty()) {
            log.warn("No primary key for " + clazz)
        }

        createConstructor()
        createSelectPreparedStatement()
        createInsertPreparedStatement()
        createUpdatePreparedStatement()
        createDeletePreparedStatement()
    }

    private fun createConstructor() {
        try {
            constructorValue = clazz.getConstructor()
        } catch (e: NoSuchMethodException) {
            log.error("EntityHolder.createConstructor", e)
        }
    }

    private fun initField(field: Field) {
        val isTransient = field.getAnnotation(Transient::class.java) != null
        if (isTransient || Modifier.isStatic(field.modifiers) || Modifier.isFinal(field.modifiers)) {
            return
        }

        val entityField = EntityField(this, field, loader)
        entityField.init()
        getEntityFields().add(entityField)
    }

    private fun createSelectPreparedStatement() {
        val sb = StringBuilder()

        sb.append("select ")

        var i = 0
        for (field in getEntityFields()) {
            if (!field.isForeign()) {
                sb.append(field.getColumnName())
                if (i != getEntityFields().size - 1) {
                    sb.append(", ")
                }
            }
            i++
        }

        sb.append(String.format(" from %s where ", getTableName()))
        var init = true
        for (field in getPrimaryKey()) {
            if (init) {
                init = false
            } else {
                sb.append(" and ")
            }
            sb.append(String.format("%s = ?", field.getColumnName()))
        }

        log.info(sb.toString())

        setPreparedSelectStatement(sb.toString())
    }

    fun getTableName(): String? = tableNameValue

    fun setTableName(tableName: String?) {
        tableNameValue = tableName
    }

    fun getEntityFields(): MutableList<EntityField> = entityFieldsList

    fun addPrimaryKey(entityField: EntityField) {
        getPrimaryKey().add(entityField)
    }

    fun getPrimaryKey(): MutableList<EntityField> = primaryKeyList

    fun getConstructor(): Constructor<*>? = constructorValue

    override fun toString(): String {
        return "EntityHolder{" +
            "primaryKey=" + primaryKeyList +
            ", clazz=" + clazz +
            ", tableName='" + tableNameValue + '\'' +
            '}'
    }

    fun getPreparedSelectStatement(): String? = preparedSelectStatementValue

    fun getPreparedInsertStatement(): String? = preparedInsertStatementValue

    fun getPreparedUpdateStatement(): String? = preparedUpdateStatementValue

    fun getPreparedDeleteStatement(): String? = preparedDeleteStatementValue

    fun setPreparedSelectStatement(preparedSelectStatement: String?) {
        preparedSelectStatementValue = preparedSelectStatement
    }

    @Throws(
        SQLException::class,
        IllegalAccessException::class,
        InvocationTargetException::class,
        InstantiationException::class
    )
    fun createEntitiesfromResultSet(resultSet: ResultSet): MutableList<Any?> {
        val objs = ArrayList<Any?>()
        if (resultSet.next()) {
            val obj: Any? = getConstructor()!!.newInstance()

            var idx = 1
            for (entityField in getEntityFields()) {
                if (entityField.isForeign()) {
                    continue
                }

                if (entityField.isPrimitive()) {
                    val value = resultSet.getObject(idx)
                    entityField.getSetter()!!.invoke(obj, value)
                } else {
                    entityField.load(this)
                }
                idx++
            }

            objs.add(obj)
        }

        return objs
    }

    private fun initSettersGetters() {
        getters = HashMap()
        setters = HashMap()
        for (method: Method in clazz.methods) {
            val lowerName = method.name.lowercase()
            if (lowerName.startsWith("get")) {
                getters!![lowerName] = method
            } else if (lowerName.startsWith("set")) {
                setters!![lowerName] = method
            }
        }
    }

    fun getSetterByName(methodName: String?): Method? {
        if (setters == null) {
            initSettersGetters()
        }
        return setters!![methodName!!.lowercase()]
    }

    fun getGetterByName(methodName: String?): Method? {
        if (getters == null) {
            initSettersGetters()
        }
        return getters!![methodName!!.lowercase()]
    }

    private fun createDeletePreparedStatement() {
        preparedDeleteStatementValue = "DELETE FROM " +
            getTableName() + " WHERE ID = ?"
    }

    private fun createUpdatePreparedStatement() {
        val sb = StringBuilder("UPDATE ")
            .append(getTableName())
            .append("\" + \r\n")

        for (field in getEntityFields()) {
            if (!field.getColumnName().equals("id", ignoreCase = true)) {
                sb.append("\"").append(field.getColumnName()).append(" = ?,").append("\" + \r\n")
            }
        }
        sb.append("\" WHERE ID = ?")
        preparedUpdateStatementValue = sb.toString()
    }

    private fun createInsertPreparedStatement() {
        val sb = StringBuilder("INSERT INTO ")
            .append(getTableName())
            .append("(\" + \r\n")

        for (field in getEntityFields()) {
            if (!field.getColumnName().equals("id", ignoreCase = true)) {
                sb.append("\"").append(field.getColumnName()).append(", ").append("\" + \r\n")
            }
        }

        sb.append("\" id, \" + \r\n")
        sb.append("\") VALUES (")

        sb.append("?, ".repeat(getEntityFields().size))

        sb.deleteCharAt(sb.length - 1)
        sb.deleteCharAt(sb.length - 1)
        sb.append(");")
        preparedInsertStatementValue = sb.toString()
    }

    companion object {
        private val log = LogManager.getLogger()
    }
}
