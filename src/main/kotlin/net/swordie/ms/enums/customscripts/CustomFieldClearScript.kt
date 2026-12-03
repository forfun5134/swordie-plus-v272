package net.swordie.ms.enums.customscripts

/** The maps that run a clear script when their objective is met, and which script that is. */
enum class CustomFieldClearScript(private val scriptName: String, vararg fieldIds: Int) {

    ShowClear("clear_showClear", 940205100, 401070000, 401100400, 401070700, 401070800),
    Clear450001380("clear_450001380", 450001380),

    /** Lionheart Questline. */
    Clear_first_towertop_enter("first_towertop_enter", 211060201),

    /** Lionheart Questline. */
    Clear_second_towertop_enter("second_towertop_enter", 211060401),

    /** Lionheart Questline. */
    Clear_third_towertop_enter("third_towertop_enter", 211060601),

    /** Cygnus 3rd job adv. Dimensional Crack dark rooms 922010401-405 are counted by DimensionalCrackInstanceHelper. */
    Clear922030400("clear_922030400", 922030400);

    /** The maps this script clears (the Java stores them in a Set). */
    private val fieldIds: Set<Int> = fieldIds.toSet()

    fun getScriptName(): String = scriptName

    fun getFieldIds(): Set<Int> = fieldIds

    companion object {
        /** @return the name of the clear script [id] runs, or null when it runs none */
        @JvmStatic
        fun byFieldId(id: Int): String? = values().firstOrNull { it.getFieldIds().contains(id) }?.getScriptName()
    }
}
