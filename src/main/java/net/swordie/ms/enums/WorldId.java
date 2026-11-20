package net.swordie.ms.enums;

import net.swordie.ms.util.Util;

/**
 * @author Sjonnie
 * Created on 3/19/2019.
 */
public enum WorldId {
    Scania(0),
    Bera(1),
    Broa(2),
    LunaKR(3),
    ZenithKR(4),
    CroaKR(5),
    Mardia(6), //?
    Kradia(7), //?
    Yellonde(8), //?
    Demethos(9), //?
    UnionKR(10),
    ElNido(11), //?
    Zenith(12), //?
    Arcania(13), //?
    Chaos(14), //?
    Nova(15), //?
    ElysiumKR(16),
    Aurora(17),
    Elysium(18),
    Scania2(19), // 272: the client's Scania (UI.wz Login.img WorldSelect/worldList); 0 has no button
    EnosisKR(29),
    LunaEU(30),
    Elysium2(31), //?
    Quanah(40), // 272: GMS's World Leap target of its Challenger-Heroic world
    RedKR(43),
    AuroraKR(44),
    Kronos(45),
    Euboot(46),
    YetiPinkBeanKR(47),
    Burning(48),
    BurningEU(49),
    ArcaneKR(50),
    NovaKR(51),
    Challenger(52),
    YetiPinkBeanKR2(53),
    Hyperion(70), // 272: GMS's second Heroic world

    Tespia(100),


    ;

    private int val;

    WorldId(int val) {
        this.val = val;
    }

    /** Preserve historical configuration files while using the v271 name for world 45. */
    public static WorldId fromConfig(String name) {
        return "Reboot".equals(name) ? Kronos : valueOf(name);
    }

    /** @throws IllegalArgumentException no world has this number */
    public static WorldId fromVal(int val) {
        WorldId world = Util.findWithPred(values(), w -> w.getVal() == val);
        if (world == null) {
            throw new IllegalArgumentException("No world is numbered " + val);
        }
        return world;
    }

    public int getVal() {
        return val;
    }

}