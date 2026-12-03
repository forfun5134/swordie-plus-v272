package net.swordie.ms.client.soulcollection

/** The bosses a soul can come from, in the order the soul collection numbers them. */
enum class BossSoulType(private val v: Int) {
    Cygnus(0),
    VonLeon(1),
    SpiritOfRock(2),
    Ephenia(3),
    Balrog(4),
    PrisonGuardAni(5),
    MuGong(6),
    Ursus(7),
    Magnus(8),
    Arkarium(9),
    PinkBean(10),
    Lotus(11),
    Damien(12),
    BlackKnight(13),
    MadMage(14),
    ViciousHunter(15),
    RampantCyborg(16),
    BadBrawler(17),
    Zakum(18),
    Hilla(19),
    VonBon(20),
    Pierre(21),
    CrimsonQueen(22),
    Vellum(23),
    CaptainDarkgoo(24),
    Xerxes(25),
    Rex(26),
    Pianus(27),
    DragonRider(28),
    Lucid(29),
    Papulatus(30),
    Will(31),
    VerusHilla(32),
    Darknell(33);

    fun getVal(): Int = v

    companion object {
        /** @return the boss with this value, or null */
        @JvmStatic
        fun getByVal(`val`: Int): BossSoulType? = entries.firstOrNull { it.getVal() == `val` }
    }
}
