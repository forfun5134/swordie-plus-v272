// Signature-only stand-in for the HikariCP pool the ORM's data source wraps.
//
// The real build takes it from Maven; the sandbox has no HikariCP jar, and the data source only calls setters and
// hands the built object to DataSource.getConnection(), so only the shapes matter for type checking.
package com.zaxxer.hikari

import java.sql.Connection
import java.util.Properties

open class HikariConfig {
    var jdbcUrl: String? = null
    var username: String? = null
    var password: String? = null
    var leakDetectionThreshold: Long = 0
    var maximumPoolSize: Int = 0
    var isAutoCommit: Boolean = true
    private val dataSourceProperties: Properties = Properties()

    fun addDataSourceProperty(propertyName: String, value: Any?) {
        dataSourceProperties.setProperty(propertyName, value.toString())
    }

    fun getDataSourceProperties(): Properties = dataSourceProperties
}

class HikariDataSource @JvmOverloads constructor(config: HikariConfig? = null) : AutoCloseable {
    fun getConnection(): Connection = throw UnsupportedOperationException("stub")

    override fun close() {}
}
