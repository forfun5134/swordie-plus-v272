package net.swordie.ms.client.jobs.anima;

import net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat;
import net.swordie.ms.client.jobs.anima.Lara.VeinType;
import net.swordie.ms.util.Position;

import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Set;

/**
 * Which attribute Dragon Vein Absorption takes. v271 has no vein objects: the veins are Lara's Eruptions still on
 * the field, and the client only sends where Absorption was cast.
 */
public final class DragonVeinAbsorption {

    /** The order veins are found in when no Eruption is waiting (sun, river, wind). */
    static final List<VeinType> VEIN_ORDER = List.of(VeinType.SUN_VEIN, VeinType.WATER_VEIN, VeinType.WIND_VEIN);

    /** An erupted vein: its attribute and where it is. */
    public record Vein(VeinType type, Position position) {
    }

    /**
     * One attribute's Absorption: its buff stat, the passive holding the 4th job level, the spirit summon and the
     * attack it adds to Essence Sprinkle (4th job and HEXA), and the Eruption summons/areas that are its veins.
     */
    public enum Spirit {
        RIVER(VeinType.WATER_VEIN, CharacterTemporaryStat.AbsorptionWater, Lara.ABSORPTION_RIVER_PUDDLE_DOUSE_PASSIVE,
                Lara.ABSORPTION_RIVER_PUDDLE_DOUSE_ACTIVE_1, Lara.ABSORPTION_RIVER_PUDDLE_DOUSE_ACTIVE_2,
                Lara.HEXA_ABSORPTION_RIVER_SPIRIT, Lara.HEXA_ABSORPTION_RIVER_PUDDLE_DOUSE,
                Set.of(Lara.ERUPTION_HEAVING_RIVER_ACTIVE_1, Lara.ERUPTION_HEAVING_RIVER_UPGRADE_4_ACTIVE_1,
                        Lara.HEXA_ERUPTION_HEAVING_RIVER)),
        WIND(VeinType.WIND_VEIN, CharacterTemporaryStat.AbsorptionWind, Lara.ABSORPTION_FIERCE_WIND_PASSIVE,
                Lara.ABSORPTION_FIERCE_WIND_ACTIVE_1, Lara.ABSORPTION_FIERCE_WIND_ACTIVE_2,
                Lara.HEXA_ABSORPTION_WIND_SPIRIT, Lara.HEXA_ABSORPTION_FIERCE_WIND,
                Set.of(Lara.ERUPTION_WHIRLWIND_ACTIVE_1, Lara.ERUPTION_WHIRLWIND_UPGRADE_4_ACTIVE_1,
                        Lara.HEXA_ERUPTION_WHIRLWIND)),
        SUN(VeinType.SUN_VEIN, CharacterTemporaryStat.AbsorptionSun, Lara.ABSORPTION_SUNLIT_GRAIN_PASSIVE,
                Lara.ABSORPTION_SUNLIT_GRAIN_ACTIVE_1, Lara.ABSORPTION_SUNLIT_GRAIN_ACTIVE_2,
                Lara.HEXA_ABSORPTION_SUN_SPIRIT, Lara.HEXA_ABSORPTION_SUNLIT_GRAIN,
                Set.of(Lara.ERUPTION_SUNRISE_WELL_ACTIVE_1, Lara.ERUPTION_SUNRISE_WELL_ACTIVE_2,
                        Lara.ERUPTION_SUNRISE_WELL_UPGRADE_4_ACTIVE_1, Lara.ERUPTION_SUNRISE_WELL_UPGRADE_4_ACTIVE_2,
                        Lara.HEXA_ERUPTION_SUNRISE_WELL_LAVA)),
        ;

        public final VeinType vein;
        public final CharacterTemporaryStat stat;
        public final int passive, summon, attack, hexaSummon, hexaAttack;
        public final Set<Integer> eruptions;

        Spirit(VeinType vein, CharacterTemporaryStat stat, int passive, int summon, int attack, int hexaSummon,
               int hexaAttack, Set<Integer> eruptions) {
            this.vein = vein;
            this.stat = stat;
            this.passive = passive;
            this.summon = summon;
            this.attack = attack;
            this.hexaSummon = hexaSummon;
            this.hexaAttack = hexaAttack;
            this.eruptions = eruptions;
        }

        public static Spirit byVein(VeinType vein) {
            return Arrays.stream(values()).filter(s -> s.vein == vein).findFirst().orElse(null);
        }

        /** The spirit whose veins include this Eruption summon or area, else null. */
        public static Spirit byEruption(int skillId) {
            return Arrays.stream(values()).filter(s -> s.eruptions.contains(skillId)).findFirst().orElse(null);
        }
    }

    private DragonVeinAbsorption() {
    }

    /**
     * The erupted vein nearest the cast, else the last Eruption not absorbed yet, else the vein after the last
     * absorbed one in {@link #VEIN_ORDER}.
     */
    public static VeinType pick(Position cast, Collection<Vein> veins, VeinType lastErupted, VeinType lastAbsorbed) {
        Vein nearest = null;
        double best = Double.MAX_VALUE;
        for (Vein vein : veins) {
            if (vein == null || vein.type() == null || !VEIN_ORDER.contains(vein.type())) {
                continue;
            }
            double d = cast == null || vein.position() == null ? Double.MAX_VALUE : cast.distanceTo(vein.position());
            if (nearest == null || d < best) {
                nearest = vein;
                best = d;
            }
        }
        if (nearest != null) {
            return nearest.type();
        }
        if (lastErupted != null && VEIN_ORDER.contains(lastErupted)) {
            return lastErupted;
        }
        int last = lastAbsorbed == null ? -1 : VEIN_ORDER.indexOf(lastAbsorbed);
        return VEIN_ORDER.get((last + 1) % VEIN_ORDER.size());
    }
}
