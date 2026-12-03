package net.swordie.orm.util

object ORMUtil {

    @JvmStatic
    fun getQueryHeader(tableName: String, columns: List<String>): String =
        String.format("INSERT INTO %s (%s) VALUES ", tableName, columns.joinToString(", "))

    @JvmStatic
    fun getFillInArgs(size: Int, collectionSize: Int): String {
        val columnStr = "?,".repeat(size)
        val valueStr = String.format("(%s),", columnStr.substring(0, columnStr.length - 1))
        val valuesStr = valueStr.repeat(collectionSize)
        return valuesStr.substring(0, valuesStr.length - 1)
    }

    @JvmStatic
    fun getOnDuplicateKeyUpdate(): String = " ON DUPLICATE KEY UPDATE "

    @JvmStatic
    fun getUpdateValues(columns: List<String>, keyColumn: String): String {
        val queryBuilder = StringBuilder()
        for (column in columns) {
            if (column.equals(keyColumn, ignoreCase = true)) {
                continue
            }
            queryBuilder.append(String.format("%s = VALUES(%s),", column, column))
        }

        queryBuilder.deleteCharAt(queryBuilder.length - 1) // remove last comma
        return queryBuilder.toString()
    }

    @JvmStatic
    fun getBatchQuery(tableName: String, columns: List<String>, keyColumn: String, collectionSize: Int): String =
        String.format(
            "%s%s%s%s",
            getQueryHeader(tableName, columns),
            getFillInArgs(columns.size, collectionSize),
            getOnDuplicateKeyUpdate(),
            getUpdateValues(columns, keyColumn)
        )
}
