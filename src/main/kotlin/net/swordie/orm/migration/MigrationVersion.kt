package net.swordie.orm.migration

import net.swordie.ms.util.FileTime

/**
 * Created on 02/06/2021.
 *
 * @author Asura
 */
class MigrationVersion {
    private var version: Int = 0
    private var scriptName: String? = null
    private var executedAt: FileTime? = null

    constructor()

    constructor(version: Int, scriptName: String?, executedAt: FileTime?) {
        this.version = version
        this.scriptName = scriptName
        this.executedAt = executedAt
    }

    fun getVersion(): Int = version

    fun setVersion(version: Int) {
        this.version = version
    }

    fun getScriptName(): String? = scriptName

    fun setScriptName(scriptName: String?) {
        this.scriptName = scriptName
    }

    fun getExecutedAt(): FileTime? = executedAt

    fun setExecutedAt(executedAt: FileTime?) {
        this.executedAt = executedAt
    }
}
