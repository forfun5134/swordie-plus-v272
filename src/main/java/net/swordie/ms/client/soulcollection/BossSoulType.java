package net.swordie.ms.client.soulcollection;

import java.util.Arrays;

/**
 * Created on 02/07/2021.
 *
 * @author Asura
 */
public enum BossSoulType {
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
    Darknell(33),

    ;
    private int val;

    BossSoulType(int val) {
        this.val = val;
    }

    public int getVal() {
        return val;
    }

    public static BossSoulType getByVal(int val) {
        return Arrays.stream(values()).filter(bst -> bst.getVal() == val).findFirst().orElse(null);
    }
}
