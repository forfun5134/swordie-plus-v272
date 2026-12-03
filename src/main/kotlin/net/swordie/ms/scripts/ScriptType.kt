package net.swordie.ms.scripts

/** The kinds of script the server runs, and the directory each lives in. */
enum class ScriptType(private val dir: String) {
    None(""),
    Npc("npc"),
    Field("field"),
    FirstEnterField("field"),
    Portal("portal"),
    Reactor("reactor"),
    Item("item"),
    Quest("quest");

    fun getDir(): String = dir

    /** @return the other script types that would answer the same name */
    fun getClashingScriptTypes(): Array<ScriptType> = when (this) {
        None -> emptyArray()
        Field -> arrayOf(ScriptType.Field)
        FirstEnterField -> arrayOf(ScriptType.FirstEnterField)
        Npc, Portal, Item, Quest -> arrayOf(ScriptType.Npc, ScriptType.Portal, ScriptType.Item, ScriptType.Quest)
        Reactor -> arrayOf(ScriptType.Reactor)
    }
}
