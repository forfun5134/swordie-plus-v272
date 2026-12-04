package net.swordie.ms.loaders

/** The data classes the loaders keep, and the ones that also have a .dat file. */
object DataClasses {

    @JvmField
    val dataClasses: MutableList<Class<*>> = ArrayList()

    @JvmField
    val datCreators: MutableList<Class<*>> = ArrayList()

    init {
        dataClasses.addAll(
            listOf(
                ItemData::class.java,
                SkillData::class.java,
                FieldData::class.java,
                EtcData::class.java,
                MonsterCollectionData::class.java,
            )
        )
        datCreators.addAll(
            listOf(
                QuestData::class.java,
                FieldData::class.java,
                ItemData::class.java,
                MobData::class.java,
                NpcData::class.java,
                ReactorData::class.java,
                SkillData::class.java,
                StringData::class.java,
                VCoreData::class.java,
                EtcData::class.java,
                FamiliarData::class.java,
            )
        )
    }
}
