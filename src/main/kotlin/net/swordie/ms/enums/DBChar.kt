package net.swordie.ms.enums

/**
 * @author Five
 */
enum class DBChar(
    internal var uFlag: Long
) {

    None(0),
    Character(0x1),
    Money(0x2),
    ItemSlotEquip(0x4),
    ItemSlotConsume(0x8),
    ItemSlotInstall(0x10),
    ItemSlotEtc(0x20),
    ItemSlotCash(0x40),
    InventorySize(0x80),
    SkillRecord(0x100),
    QuestRecord(0x200),
    MinigameRecord(0x400),
    CoupleRecord(0x800),
    MapTransfer(0x1000),
    QuestComplete(0x4000),
    SkillCooltime(0x8000),
    MonsterBookCard(0x10000),
    MonsterBookCover(0x20000),
    QuestRecordEx(0x40000),
    AvatarLook(0x80000),
    EquipExtension(0x100000),
    WildHunterInfo(0x200000),
    FamiliarCodex(0x400000),
    ItemPot(0x800000),
    EquipExt(0x1000000),
    ExpConsumeItem(0x2000000),
    ShopBuyLimit(0x4000000),
    VisitorLog4(0x8000000),
    ChosenSkills(0x10000000),
    StolenSkills(0x20000000),
    Unk40000000(0x40000000),
    CharacterPotential(0x80000000L),
    Familiar(0x80000000L),
    HonorInfo(0x100000000L),
    Unk200000000(0x200000000L),
    ReturnEffectInfo(0x400000000L),
    DressUpInfo(0x800000000L),
    CoreInfo(0x1000000000L),
    FarmPotential(0x2000000000L),
    FarmUserInfo(0x4000000000L),
    MemorialCubeInfo(0x8000000000L),
    Unk10000000000(0x10000000000L),
    ActiveDamageSkin(0x20000000000L),
    LikePoint(0x40000000000L),
    ZeroInfo(0x80000000000L),
    Unk100000000000(0x100000000000L),
    Avatar(0x200000000000L),
    CashItemInvInfo(0x800000000000L),
    RedLeafInfo(0x800000000000L),
    SoulCollection(0x1000000000000L),
    RunnerGameRecord(0x2000000000000L),
    MonsterCollection(0x4000000000000L),
    Unk8000000000000(0x8000000000000L),
    Unk10000000000000(0x10000000000000L),
    VMatrix(0x20000000000000L),
    Achievement(0x40000000000000L),
    DamageSkin(0x80000000000000L),
    MemorialFlameInfo(0x100000000000000L),
    Unk200000000000000(0x200000000000000L),
    Unk400000000000000(0x400000000000000L),
    Emoticon(0x800000000000000L),
    Unk1000000000000000(0x1000000000000000L),
    CoreAura(0x2000000000000000L),
    Commerce(0x4000000000000000L),
    Unk8000000000000000((0x8000000000000000UL).toLong()),
    All((0xFFFFFFFFFFFFFFFFUL).toLong());

    fun get(): Long = uFlag
    fun isInMask(mask: Long): Boolean = (mask.and(get())) != 0L
    fun isInMask(mask: DBChar): Boolean = (mask.get().and(get())) != 0L
    fun remove(mask: DBChar) {
    if (isInMask(mask)) {
        uFlag = uFlag xor mask.get()
    }
    }
    fun add(mask: DBChar) {
    uFlag = uFlag or mask.get()
    }
}
