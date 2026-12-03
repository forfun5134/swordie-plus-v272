package net.swordie.ms.life.pet

/** A pet's unlocked abilities, one bit each. */
enum class PetSkill(private val v: Int) {
    ITEM_PICKUP(0x1),
    EXPANDED_AUTO_MOVE(0x2),
    AUTO_MOVE(0x4),
    IGNORE_ITEM(0x8),
    EXPIRED_PICKUP(0x10),
    AUTO_HP(0x20),
    AUTO_MP(0x40),
    AUTO_BUFF(0x80),
    AUTO_FEED(0x100),
    FATTEN_UP(0x200),
    PET_SHOP(0x400),
    RECALL(0x800),
    AUTO_SPEAKING(0x1000),
    AUTO_ALL_CURE(0x2000);

    fun getVal(): Int = v
}
