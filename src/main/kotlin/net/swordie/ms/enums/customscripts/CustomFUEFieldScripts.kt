package net.swordie.ms.enums.customscripts

/** The custom First User Enter field scripts: run once, when the first player enters the map. */
enum class CustomFUEFieldScripts(private val id: Int) {

    /** Maple Tree Hill: enter_maple runs per character (CustomFieldScripts). */
    fue_none(10000),

    /** Lucid Phase 1 Field. */
    Fenter_450004150(450004150),

    /** Lucid Reward Field. */
    Fenter_450004300(450004300);

    fun getVal(): Int = id

    companion object {
        @JvmStatic
        fun getByVal(id: Int): CustomFUEFieldScripts? = values().firstOrNull { it.getVal() == id }
    }
}
