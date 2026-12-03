package net.swordie.ms.enums

/**
 * Dimensional Mirror destinations. The v265 window (UIWindow5.img/dimensionalMirror) has three fixed cards: slot 0 is
 * the locked Dimensional Battleground card, slot 1 Maple Chronicle (Grand Athenaeum), slot 2 Party Quest. Each entry carries its card slot
 * and Move sends that slot back (client 0x143f9a220), so only the SLOTS destinations are listed.
 */
enum class DimensionalMirrorType(
    internal val id: Int,
    private val name_: String,
    internal val desc: String,
    internal val reqLv: Int,
    internal val questID: Int,
    internal val isParty: Boolean,
    internal val items: List<Int>,
    internal val warpTo: Int
) {

    MuLungDojo(1207, "Mu Lung Dojo", "Challenge Mu Lung Dojo and see how strong you REALLY are.", 105, 0, false, listOf(1082392, 1082393, 1082394), 925020000),
    EreveConference(7998, "Ereve Conference Pavilion", "The Maple Alliance has been formed at the Continental Conference. \nBattle the Black Mage in 'Black Heaven' and 'Heroes of Maple'!", 75, 0, false, listOf(1142769, 1142804, 3015030, 3700350, 3017016), 913050010),
    Azwan(7892, "Fight for Azwan", "Eliminate the remainder of Hilla's forces in the Azwan area.", 120, 0, false, listOf(1162009, 2430690, 1032136), 262000000),
    EvoLab(1819, "Evolution Lab", "Ready for the wonders of the Evolution System?", 105, 1801, false, listOf(1162013, 4001832, 2431935, 2431936), 957000000),
    DimensionInvasion(31836, "Dimension Invasion", "Defeat the invaders before it's too late!", 140, 0, false, listOf(1082488, 1082489, 1142527, 1142528, 1142529, 1142530), 940020000),
    CrimsonheartCastle(31265, "Crimsonheart Castle", "A message from Masteria... What's going on?", 130, 31241, false, listOf(1142619, 2431935, 2431936), 301000000),
    GrandAthenaeum(32670, "Grand Athenaeum", "Head to the Grand Athenaeum to experience various stories.", 100, 0, false, listOf(1122263, 3018038, 3018591), 302000000),
    PartyQuestEntrance(7887, "Party Quests", "It's more fun when you play with friends! Create a party \\nto participate in a special mission.", 50, 0, true, listOf(1003762, 1022073, 1022175, 1902048, 2432131), 910002000),
    TowerOfOz(7839, "Tower of Oz", "Conquer the underwater tower known as the Tower of Oz to help Alicia's Soul.", 140, 42009, false, listOf(2028263, 2432465), 992000000),
    FriendStory(33041, "FriendStory", "Experience FriendStory, the first spin-off of MapleStory!", 100, 32707, false, listOf(1182079, 3015119, 3010875, 2432776, 2432788), 100000004),
    MonsterPark(7900, "Monster Park", "Massive EXP and different daily rewards await you!", 105, 0, false, listOf(2434746, 2434747, 2434748, 2434749, 2434750, 2434751, 2434745), 951000000),
    RootAbyss(30028, "Root Abyss", "Battle the seal guardians to weaken them. \nThe future of Maple World is in your hands.", 125, 30000, false, listOf(1003715, 1003716, 1003717, 1003718), 105200000),
    Ursus(33553, "Ursus", "Think you can take on Ursus the Destroyer?", 100, 0, true, listOf(3015279, 2434509, 2434389, 3700334, 1142879), 970072200),
    GhostPark(0, "Ghost Park", "", 1, 0, false, listOf(), 0),
    PrincessNo(58971, "Princess No Party Quest", "Do you want to challenge Princess No?", 140, 58913, true, listOf(2432755, 2432754, 2432753, 3010864), 811000999),
    EventHall(5399, "Event Hall", "Do you want to move to Event Hall?", 1, 0, false, listOf(), 820000000),
    AlienVisitor(17201, "Alien Visitor", "Do you want to move to Alien Visitor?", 200, 0, false, listOf(1113038, 1122256, 1032191, 1132230, 1003893), 861000000),
    Commerci(17699, "Theme Dungeon:\r\n Commerci Republic", "Do you want to move to Commerci Republic?", 140, 17600, false, listOf(1142981, 1302299, 1382232, 1452227, 1332249, 1492200), 865010200),
    HyperspaceCube(0, "Hyperspace Cube", "", 1, 0, false, listOf(), 0),
    Afterlands(63255, "Afterlands", "Do you want to move to Afterlands?", 75, 63020, false, listOf(1202237, 1202238, 1202239, 1202240), 867113100),
    MushroomShrine(0, "Mushroom Shrine", "", 1, 0, false, listOf(), 0),
    AbrupBaseCamp(0, "Abrup Base Camp", "", 1, 0, false, listOf(), 0),
    NewLeafCity(0, "New Leaf City", "", 1, 0, false, listOf(), 0),
    Gollux(0, "Gollux", "", 1, 0, false, listOf(), 0),
    MapleTour(0, "Maple Tour", "", 1, 0, false, listOf(), 0),
    DimensionalBattleground(0, "Dimensional Battleground", "Battle Cross World bosses with heroes from other worlds!", 200, 0, false, listOf(), 0);

    fun getID(): Int = id
    fun getName(): String = name_
    fun getDesc(): String = desc
    fun getReqLv(): Int = reqLv
    fun getQuestID(): Int = questID
    fun isParty(): Boolean = isParty
    fun getItems(): List<Int> = items
    fun getWarpTo(): Int = warpTo
    fun isAvailable(): Boolean = id != 0 && warpTo != 0 && net.swordie.ms.loaders.FieldData.getFieldInfoById(warpTo) != null

    companion object {
        /** Card slot -> destination; slot 0 is the locked Dimensional Battleground card (no destination). */
        @JvmField
        val SLOTS = arrayOf(DimensionalBattleground, GrandAthenaeum, PartyQuestEntrance)

        @JvmStatic
        fun getBySlot(slot: Int): DimensionalMirrorType? = if (slot < 0 || slot >= SLOTS.size || SLOTS[slot] == null || !SLOTS[slot].isAvailable()) null else SLOTS[slot]
        @JvmStatic
        fun getById(id: Int): DimensionalMirrorType? = if (id == 0) null else values().firstOrNull { it.getID() == id }
    }
}
