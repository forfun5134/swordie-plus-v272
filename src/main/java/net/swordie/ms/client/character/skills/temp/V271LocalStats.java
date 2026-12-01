package net.swordie.ms.client.character.skills.temp;

import net.swordie.ms.ServerConstants;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.atom.forceatom.StopForceAtom;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.loaders.DataTable;
import net.swordie.ms.util.Util;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.*;

/**
 * Local buff packets for the v271 client (TEMPORARY_STAT_SET / TEMPORARY_STAT_RESET).
 * Mask: 40 little-endian ints, index i = word i / 32, bit 1 << (i % 32). Stats come from resources/v271-cts-local.tsv;
 * a stat that is not listed there is left out of the packet entirely. Remote packets keep the old layout.
 */
public final class V271LocalStats {

    private static final Logger log = LogManager.getLogger(V271LocalStats.class);
    private static final String FILE = ServerConstants.RESOURCES_DIR + "/v271-cts-local.tsv";

    public static final int MASK_INTS = 40;
    /** Indices past this are storage only in the client (its bit test errors on them). */
    public static final int LAST_INDEX = 1263;

    /** Any of these in the mask makes every generic value an int (otherwise a short), for the whole packet. */
    private static final int[] WIDE = {202, 206, 325, 388, 394, 447, 467, 481, 484, 498, 513, 515, 518, 541, 556, 585,
            587, 592, 606, 607, 611, 645, 698, 732, 810, 1030, 1056, 1077};
    /** Any of these in the mask adds one byte after the set packet's six flag bytes, and one to a reset. */
    private static final int[] MOVING = {9, 10, 45, 46, 57, 200, 201, 202, 206, 306, 307, 315, 329, 331, 332, 334, 338,
            349, 378, 379, 383, 388, 399, 423, 429, 464, 472, 483, 484, 498, 511, 521, 522, 558, 585, 586, 591, 617, 660,
            662, 758, 759, 812, 813, 830, 915};
    /**
     * Grouped (two-state) stats: wire id = mask index - 200 (ids 0-8 are indices 200-208; 202/206 seed the client's
     * mount mask, 200/201/202/206 are moving stats as in the old order). Each payload starts with B4 value, B4 reason,
     * D1 sign, D4 relative time (13 bytes); ids 0, 1, 5, 6 add D2 expire seconds, 3 adds D1 D4 D2. Ids 0-7 follow the
     * old two-state order (bits 928-935, same payload widths), so 7 is Pathfinder's Relic Gauge (base only, value =
     * gauge). 4 (GuidedBullet) and 8 add four D4; they only go out empty, in another player's enter packet.
     */
    private static final Map<CharacterTemporaryStat, Integer> GROUP = new EnumMap<>(Map.of(
            DashSpeed, 0, DashJump, 1, RideVehicle, 2, PartyBooster, 3, Undead, 5, RideVehicleExpire, 6,
            RelicGauge, 7));
    static final int GROUP_BASE = 200;
    static final int GROUP_IDS = 9;
    /** The sign byte of a group time counted back from now. */
    private static final int PAST_TIME = 1;
    /** Ids 4 and 8 carry four more ints. */
    private static final int WIDE_GROUP_INTS = 4;
    /** The int Spirit Ward's explicit field holds on GMS, whatever the shield count. */
    private static final int SPIRIT_GUARD_FLAG = 1;
    /** The int GMS v272 sends in Chains of Command's explicit field. */
    private static final int CHAIN_COMMAND_FLAG = 1;
    /** The mount groups: a reset of either reads one more byte at the end. */
    private static final int[] MOUNT = {202, 206};
    /** Indie indices whose removal makes the reset carry the counted Indie section. */
    private static final int INDIE_LAST = 90;
    private static final int INDIE_NO_RESET_SECTION = 47;

    /** Explicit fields read after the generic values and before the group count, in client order. */
    static final CharacterTemporaryStat[] EXTRAS_EARLY = {
            Dice, CurseOfCreation, CurseOfDestruction, KeyDownMoving, Judgement, StackBuff, Trinity, ElementalCharge,
            LifeTidal, AntiMagicShell, IgnoreTargetDEF, StopForceAtomInfo, SmashStack, MobZoneState, RadiantOrb, Slow,
            IgnoreMobpdpR, BdR, DropRIncrease, PoseType, Beholder, CrossOverChain, ImmuneBarrier, Stance, SharpEyes,
            AdvancedBless, UsefulAdvancedBless, Poison, SoulExalt, Bless, DotHealHPPerSecond, DotHealMPPerSecond,
            HiddenHyperLinkMaximization, SpiritGuard,
            MastemasMark, ShieldAttack, SSFShootingAttack, BattlePvPHelenaMark, PinkbeanAttackBuff, RoyalGuardState,
            MichaelSoulLink, RWCylinder, RWOverHeat, HitStackDamR, RWMagnumBlow, BladeStance, DarkSight, Stigma, TempSecondaryStat,
            CriticalGrowing, PickPocket, DivineEcho, DemonFrenzy, ShadowSpear, RhoAias, VampDeath, HolyMagicShell,
    };
    /** Explicit fields read after the Indie section, in client order. */
    static final CharacterTemporaryStat[] EXTRAS_LATE = {
            SylvidiaFlight, WingsOfGlory, LefBuffMastery, TrickBladeMobStat, SixthAssassination, MuscleMemory,
            SpecterEnergy, SpecterState, BasicCast, ScarletCast, GustCast, AbyssalCast, WillPoison, NightWalkerBat,
            MemoryOfJourneyWZ2, PMdReduce, ForbidEquipChange, ComboCounter, FifthGoddessBless, AncientGuidance, HolySymbol, AT_Attributes, AT_Energy,
            LW_Nobility, Revenant, RevenantDamage, SilhouetteMirage, HastyAura, DrainingAura, BlueAura, DarkAura,
            WeakeningAura, AuraScythe, IceAura, ParashockGuard, DivineForce, IncarnationAura, BlizzardTempest, PhotonRay,
            AbyssalLightning, CrystalGate, HolyWater, MuscleMemoryFinale, DarknessAura, SerpentScrew, ThanatosDescent,
            NABrutalPang, Magnet, YetiFuryGauge, YetiFuryMode, AT_Clone, YetiCook, NewFlying, ReincarnationMission,
            QuiverBarrage, ElementalFocus, AdrenalinBoost, DarkCloud, Stun, RPEventStat,
            CommonItemSkillContinuous, BMageDeath, LamourCarte, AdrenalinMaximum, RapidFire, Nightmare, SixthJavelinStack,
            SixthGloryWingJavelinStack, DslayerMetamorphosis, RenPlumSwordEx, SpiritAwakeningStack, Larkness,
            DemonMageChainCommand,
            DawnShieldExHP, DawnShieldWillCare, // 1054, 1055 (client 0x1413FF1BF)
            MitsuhideDebuff, MitsuhideStigma, ShineMageHourglass, ShineWarriorEternalGuardian,
    };

    /** Gauge and stack stats the client updates without the buff-added handling (the packet's silent flag). */
    private static final Set<CharacterTemporaryStat> SILENT = EnumSet.of(KeyDownMoving, AffinitySlug, SoulMP,
            ElementFlameBuff, TimeFastABuff, TimeFastBBuff, SiphonVitality, WillPoison, EpicDungeonGauge,
            RenPlumSwordEx, SpiritAwakeningStack, RenSpiritSwordExStack);

    private static final Map<CharacterTemporaryStat, Integer> INDEX = new EnumMap<>(CharacterTemporaryStat.class);
    private static final List<CharacterTemporaryStat> GENERIC = new ArrayList<>();
    private static final List<Integer> GENERIC_POSITION = new ArrayList<>();
    private static final int SECOND_POSITION_COLUMN = 5;
    private static final int SECOND_VALUE_COLUMN = 7;
    private static final String SECOND_VALUE_EMPTY = "zero";
    private static final BitSet EMPTY_POSITIONS = new BitSet();
    static final BitSet WIDE_SET = bits(WIDE);
    static final BitSet MOVING_SET = bits(MOVING);
    private static final BitSet MOUNT_SET = bits(MOUNT);

    static {
        load();
    }

    private V271LocalStats() {
    }

    private static BitSet bits(int[] idx) {
        BitSet b = new BitSet(MASK_INTS * 32);
        for (int i : idx) {
            b.set(i);
        }
        return b;
    }

    private static void load() {
        List<Map.Entry<Integer, CharacterTemporaryStat>> order = new ArrayList<>();
        try {
            for (String line : Files.readAllLines(Path.of(FILE), StandardCharsets.UTF_8)) {
                if (line.isBlank() || line.startsWith("#")) {
                    continue;
                }
                String[] p = line.split("\t", -1);
                CharacterTemporaryStat cts;
                try {
                    cts = CharacterTemporaryStat.valueOf(p[0]);
                } catch (IllegalArgumentException e) {
                    log.warn("v271 buffs: unknown stat " + p[0]);
                    continue;
                }
                INDEX.put(cts, Integer.parseInt(p[1]));
                if (p.length > 2 && !p[2].isEmpty()) {
                    order.add(Map.entry(Integer.parseInt(p[2]), cts));
                }
                if (p.length > SECOND_POSITION_COLUMN && !p[SECOND_POSITION_COLUMN].isEmpty()) {
                    int second = Integer.parseInt(p[SECOND_POSITION_COLUMN]);
                    order.add(Map.entry(second, cts));
                    if (p.length > SECOND_VALUE_COLUMN && SECOND_VALUE_EMPTY.equals(p[SECOND_VALUE_COLUMN])) {
                        EMPTY_POSITIONS.set(second);
                    }
                }
            }
        } catch (Exception e) {
            log.error("v271 buffs: cannot read " + FILE + "; no buff will be sent", e);
        }
        order.stream().sorted(Map.Entry.comparingByKey()).forEach(e -> {
            GENERIC.add(e.getValue());
            GENERIC_POSITION.add(e.getKey());
        });
        if (!INDEX.isEmpty()) {
            GROUP.forEach((cts, id) -> INDEX.putIfAbsent(cts, GROUP_BASE + id));
        }
    }

    /** Whether the v271 client gets this stat in its local buff packets. */
    public static boolean isSent(CharacterTemporaryStat cts) {
        return INDEX.containsKey(cts);
    }

    public static int getIndex(CharacterTemporaryStat cts) {
        return INDEX.getOrDefault(cts, -1);
    }

    /** The server stats sent at this client index (several can share one). */
    public static List<CharacterTemporaryStat> getStatsAt(int index) {
        List<CharacterTemporaryStat> res = new ArrayList<>();
        INDEX.forEach((cts, i) -> {
            if (i == index) {
                res.add(cts);
            }
        });
        return res;
    }

    /** Stats already warned about once (dropped from local buff packets). */
    private static final Set<CharacterTemporaryStat> DROPPED = java.util.concurrent.ConcurrentHashMap.newKeySet();

    /**
     * Stats the v272 client has no slot for: its table has no free index between the neighbours these sat between,
     * and GMS sends Weapon Aura without the stack. Kept server-side only, so no warning.
     */
    static final Set<CharacterTemporaryStat> UNSLOTTED_STATS = EnumSet.of(Warrior_AuraWeaponStack, LiberationOrb,
            LiberationOrbPassive);

    private static Map<CharacterTemporaryStat, List<Option>> sentOnly(Map<CharacterTemporaryStat, List<Option>> stats) {
        Map<CharacterTemporaryStat, List<Option>> res = new EnumMap<>(CharacterTemporaryStat.class);
        for (Map.Entry<CharacterTemporaryStat, List<Option>> e : stats.entrySet()) {
            if (e.getValue() != null && isSent(e.getKey())) {
                res.put(e.getKey(), e.getValue());
            } else if (e.getValue() != null && e.getKey().getBitPos() >= 0 && !UNSLOTTED_STATS.contains(e.getKey()) && DROPPED.add(e.getKey())) {
                // a client-side buff with no v271 slot: its skill shows nothing (plans/v271-cts-missing.tsv)
                log.warn("[Buffs] " + e.getKey() + " has no v271 slot: left out of the buff packet");
            }
        }
        return res;
    }

    public static int[] getMask(Collection<CharacterTemporaryStat> stats) {
        int[] mask = new int[MASK_INTS];
        for (CharacterTemporaryStat cts : stats) {
            int i = getIndex(cts);
            if (i >= 0) {
                mask[i >>> 5] |= 1 << (i & 31);
            }
        }
        return mask;
    }

    private static boolean intersects(Collection<CharacterTemporaryStat> stats, BitSet set) {
        for (CharacterTemporaryStat cts : stats) {
            int i = getIndex(cts);
            if (i >= 0 && set.get(i)) {
                return true;
            }
        }
        return false;
    }

    /** Stats whose set skips the effect when GMS has no stat set of the source skill to go by. */
    private static final Set<CharacterTemporaryStat> WITHOUT_EFFECT = EnumSet.of(EtherealForm, MeltDown, IndieKeyDownTime,
            SwordOfLight, RideVehicle, SpreadThrow, LW_Restore, IceAura, FireBarrier, BlessEnsenble, LW_Nobility,
            ElementalKnight, HiddenHyperLinkMaximization);
    private static final Supplier<Map<Integer, Boolean>> WITHOUT_EFFECT_BY_SKILL = DataTable.cached(
            "stat-set-without-effect",
            t -> t.rows().stream().collect(Collectors.toUnmodifiableMap(r -> r.i("skill"), r -> r.b("flag"))));
    private static final Supplier<Map<String, Boolean>> WITHOUT_EFFECT_BY_STATS = DataTable.cached(
            "stat-set-without-effect-by-stats",
            t -> t.rows().stream().collect(Collectors.toUnmodifiableMap(
                    r -> skillStatsKey(r.i("skill"), Arrays.stream(r.ints("stats"))), r -> r.b("flag"))));

    private static String skillStatsKey(int skillId, IntStream indices) {
        return skillId + ":" + indices.sorted().distinct().mapToObj(Integer::toString).collect(Collectors.joining(","));
    }

    /**
     * The set packet's flag that makes the client skip the one-time effect and stance change: on when a source skill
     * of the new stats is sent that way by GMS, for this very group of stats if GMS has it, else for the skill (an
     * Indie stat counts by the options put since the last set). A set naming a skill with no GMS rule goes by
     * its stats.
     */
    public static boolean isWithoutEffect(TemporaryStatManager tsm,
                                          Map<CharacterTemporaryStat, List<Option>> collection) {
        Map<CharacterTemporaryStat, List<Option>> stats = sentOnly(collection);
        boolean unknownSkill = false;
        for (Map.Entry<CharacterTemporaryStat, List<Option>> e : stats.entrySet()) {
            boolean indie = isIndieIndex(getIndex(e.getKey()));
            for (Option o : e.getValue()) {
                if (o == null || o.rOption <= 0 || indie && !tsm.isFresh(o)) {
                    continue;
                }
                Boolean flag = WITHOUT_EFFECT_BY_STATS.get().get(
                        skillStatsKey(o.rOption, stats.keySet().stream().mapToInt(V271LocalStats::getIndex)));
                if (flag == null) {
                    flag = WITHOUT_EFFECT_BY_SKILL.get().get(o.rOption);
                }
                if (Boolean.TRUE.equals(flag)) {
                    return true;
                }
                unknownSkill |= flag == null;
            }
        }
        return unknownSkill && stats.keySet().stream().anyMatch(WITHOUT_EFFECT::contains);
    }

    public static boolean isSilent(Collection<CharacterTemporaryStat> stats) {
        return stats.stream().anyMatch(SILENT::contains);
    }

    public static boolean hasMoving(Collection<CharacterTemporaryStat> stats) {
        return intersects(stats, MOVING_SET);
    }

    /** The moving-stat byte of both packets: the character's next stat change point. */
    public static byte nextStatChangePoint(TemporaryStatManager tsm) {
        return tsm.getChr().nextStatChangePoint();
    }

    static boolean isIndieIndex(int i) {
        return i >= 0 && i <= INDIE_LAST;
    }

    /** Active stats the client knows about (the count byte of both packets). */
    public static int getSentCount(TemporaryStatManager tsm) {
        return (int) tsm.getCurrentStats().keySet().stream().filter(V271LocalStats::isSent)
                .mapToInt(V271LocalStats::getIndex).distinct().count();
    }

    private static Option opt(Map<CharacterTemporaryStat, List<Option>> stats, CharacterTemporaryStat cts) {
        List<Option> options = stats.get(cts);
        return options != null && !options.isEmpty() && options.get(0) != null ? options.get(0) : new Option();
    }

    /**
     * The local set block: mask, generic values, explicit fields, groups, Indie stats, more explicit fields.
     * Returns the stats that were written (the caller's collection is not changed).
     */
    public static Set<CharacterTemporaryStat> encodeSet(OutPacket out, TemporaryStatManager tsm,
                                                        Map<CharacterTemporaryStat, List<Option>> collection) {
        Map<CharacterTemporaryStat, List<Option>> stats = sentOnly(collection);
        for (int m : getMask(stats.keySet())) {
            out.encodeInt(m);
        }
        boolean wide = intersects(stats.keySet(), WIDE_SET);
        BitSet written = new BitSet();
        for (int slot = 0; slot < GENERIC.size(); slot++) {
            CharacterTemporaryStat cts = GENERIC.get(slot);
            // several server stats can share one client stat: one value per read position
            if (!stats.containsKey(cts) || written.get(GENERIC_POSITION.get(slot))) {
                continue;
            }
            written.set(GENERIC_POSITION.get(slot));
            Option o = EMPTY_POSITIONS.get(GENERIC_POSITION.get(slot)) ? new Option() : opt(stats, cts);
            Char chr = tsm.getChr();
            if (cts == ReturnTeleport && chr != null) {
                out.encodeShort(chr.getPosition().getY());
                out.encodeShort(chr.getPosition().getX());
            } else if (wide) {
                out.encodeInt(o.nOption);
            } else {
                out.encodeShort(o.nOption);
            }
            out.encodeInt(o.rOption);
            out.encodeInt(o.tOption);
        }
        if (stats.containsKey(SoulMP)) {
            out.encodeInt(opt(stats, SoulMP).xOption);
            out.encodeInt(opt(stats, SoulMP).rOption);
        }
        if (stats.containsKey(FullSoulMP)) {
            out.encodeInt(opt(stats, FullSoulMP).xOption);
        }
        out.encodeShort(0); // key list
        out.encodeByte(tsm.getDefenseAtt());
        out.encodeByte(tsm.getDefenseState());
        out.encodeByte(tsm.getPvpDamage());
        out.encodeInt(opt(stats, EtherealForm).xOption);
        for (CharacterTemporaryStat cts : EXTRAS_EARLY) {
            if (stats.containsKey(cts)) {
                encodeExtra(out, tsm, stats, cts);
            }
        }
        encodeGroups(out, stats);
        encodeIndie(out, stats.keySet().stream().filter(c -> isIndieIndex(getIndex(c))).toList(), stats::get);
        for (CharacterTemporaryStat cts : EXTRAS_LATE) {
            if (stats.containsKey(cts)) {
                encodeExtra(out, tsm, stats, cts);
            }
        }
        return stats.keySet();
    }

    /** Counted Indie section: count, then per stat its index and its options. */
    static void encodeIndie(OutPacket out, List<CharacterTemporaryStat> indies,
                            java.util.function.Function<CharacterTemporaryStat, List<Option>> options) {
        List<CharacterTemporaryStat> sorted = new ArrayList<>(indies);
        sorted.sort(Comparator.comparingInt(V271LocalStats::getIndex));
        int curTime = Util.getCurrentTime();
        out.encodeInt(sorted.size());
        for (CharacterTemporaryStat cts : sorted) {
            encodeIndieEntry(out, getIndex(cts), options.apply(cts), curTime);
        }
    }

    /** One stat of the Indie section: its index, then its options in list order. */
    static void encodeIndieEntry(OutPacket out, int index, List<Option> options, int curTime) {
        List<Option> list = new ArrayList<>(options == null ? List.of() : options);
        list.removeIf(Objects::isNull);
        out.encodeInt(index);
        out.encodeInt(list.size());
        for (Option o : list) {
            out.encodeInt(o.rOption);
            out.encodeInt(o.nOption);
            out.encodeInt(o.tStart);
            out.encodeInt(curTime - o.tStart);
            out.encodeInt(o.tOption);
            out.encodeInt(0);
            out.encodeInt(o.indieValues.size());
            o.indieValues.forEach((key, value) -> {
                out.encodeInt(key);
                out.encodeInt(value);
            });
            out.encodeInt(o.indieValues2.size());
            o.indieValues2.forEach((key, value) -> {
                out.encodeInt(key);
                out.encodeInt(value);
            });
            out.encodeInt(o.indieKeyedValues.size());
            o.indieKeyedValues.forEach((key, values) -> {
                out.encodeInt(key);
                for (int value : values) {
                    out.encodeInt(value);
                }
            });
        }
    }

    /**
     * The local reset block: mask of the removed stats, the Indie section when a removed Indie stat needs it (remaining
     * options), then the moving and pose bytes and the ints of Soul Exalt, the Hourglass and the Eternal Guardian.
     */
    public static void encodeReset(OutPacket out, TemporaryStatManager tsm,
                                   Map<CharacterTemporaryStat, List<Option>> removed) {
        Map<CharacterTemporaryStat, List<Option>> stats = sentOnly(removed);
        // a client stat shared by several server stats stays while one of them is still on
        stats.keySet().removeIf(c -> tsm.getCurrentStats().keySet().stream()
                .anyMatch(o -> o != c && isSent(o) && getIndex(o) == getIndex(c)));
        for (int m : getMask(stats.keySet())) {
            out.encodeInt(m);
        }
        List<CharacterTemporaryStat> indies = stats.keySet().stream()
                .filter(c -> isIndieIndex(getIndex(c))).toList();
        if (indies.stream().anyMatch(c -> getIndex(c) != INDIE_NO_RESET_SECTION)) {
            encodeIndie(out, indies, tsm::getOptions);
        }
        if (hasMoving(stats.keySet())) {
            out.encodeByte(nextStatChangePoint(tsm));
        }
        if (stats.containsKey(PoseType)) {
            out.encodeByte(1);
        }
        if (stats.containsKey(SoulExalt)) {
            out.encodeInt(0);
        }
        if (stats.containsKey(ShineMageHourglass)) {
            out.encodeInt(0);
        }
        if (stats.containsKey(ShineWarriorEternalGuardian)) {
            out.encodeInt(0);
        }
        if (intersects(stats.keySet(), MOUNT_SET)) {
            out.encodeByte(1); // the mount groups' byte, last
        }
    }

    /** The counted group section: 4 n {4 id, payload}. Shared with the remote block (same readers). */
    static void encodeGroups(OutPacket out, Map<CharacterTemporaryStat, List<Option>> stats) {
        List<CharacterTemporaryStat> groups = new ArrayList<>();
        for (CharacterTemporaryStat cts : stats.keySet()) {
            if (GROUP.containsKey(cts)) {
                groups.add(cts);
            }
        }
        groups.sort(Comparator.comparingInt(GROUP::get));
        out.encodeInt(groups.size());
        for (CharacterTemporaryStat cts : groups) {
            encodeGroup(out, GROUP.get(cts), opt(stats, cts));
        }
    }

    /**
     * Every group id, as another player's enter packet has them: the set ones with their values, the others empty, with
     * the time since their last change (ms, counted back from now).
     */
    static void encodeAllGroups(OutPacket out, Map<CharacterTemporaryStat, List<Option>> stats, int sinceChange) {
        Map<Integer, CharacterTemporaryStat> byId = new HashMap<>();
        for (CharacterTemporaryStat cts : stats.keySet()) {
            if (GROUP.containsKey(cts)) {
                byId.put(GROUP.get(cts), cts);
            }
        }
        out.encodeInt(GROUP_IDS);
        for (int id = 0; id < GROUP_IDS; id++) {
            CharacterTemporaryStat cts = byId.get(id);
            if (cts != null) {
                encodeGroup(out, id, opt(stats, cts));
                continue;
            }
            out.encodeInt(id);
            out.encodeInt(0);
            out.encodeInt(0);
            out.encodeByte(PAST_TIME);
            out.encodeInt(sinceChange);
            switch (id) {
                case 0, 1, 5, 6 -> out.encodeShort(0);
                case 3 -> {
                    out.encodeByte(PAST_TIME);
                    out.encodeInt(Util.getCurrentTime());
                    out.encodeShort(0);
                }
                case 4, 8 -> {
                    for (int i = 0; i < WIDE_GROUP_INTS; i++) {
                        out.encodeInt(0);
                    }
                }
                default -> {
                }
            }
        }
    }

    private static void encodeGroup(OutPacket out, int id, Option o) {
        out.encodeInt(id);
        out.encodeInt(o.nOption);
        out.encodeInt(o.rOption);
        out.encodeByte(0); // sign: the time below is added to the client's clock
        out.encodeInt(0); // relative time: now
        int expire = Math.max(0, o.tOption) / 1000;
        switch (id) {
            case 0, 1, 5, 6 -> out.encodeShort(Math.min(expire, Short.MAX_VALUE));
            case 3 -> {
                out.encodeByte(0);
                out.encodeInt(0);
                out.encodeShort(Math.min(expire, Short.MAX_VALUE));
            }
            default -> {
            }
        }
    }

    /** The grouped stats among these (both packets put them in the mask at 200 + id). */
    static boolean isGroup(CharacterTemporaryStat cts) {
        return GROUP.containsKey(cts);
    }

    static int groupIndex(CharacterTemporaryStat cts) {
        return GROUP_BASE + GROUP.get(cts);
    }

    private static void encodeExtra(OutPacket out, TemporaryStatManager tsm,
                                    Map<CharacterTemporaryStat, List<Option>> stats, CharacterTemporaryStat cts) {
        Option o = opt(stats, cts);
        switch (cts) {
            case RPEventStat -> {
                // 24 x Decode4 into RP slots 2.. (0x141326a50): LEVEL, EXP, the 19 RP stats, 3
                // Unknown (SpecterBlast.rpTail in dOption); without a tail, the level alone
                int[] tail = o.dOption;
                for (int i = 0; i < TemporaryStatManager.RP_TAIL_INTS; i++) {
                    if (tail != null) {
                        out.encodeInt(i < tail.length ? tail[i] : 0);
                    } else {
                        out.encodeInt(i == 0 ? o.xOption : 0);
                    }
                }
            }
            case Dice -> {
                int[] dice = tsm.getDiceInfo();
                for (int i = 0; i < 21; i++) {
                    out.encodeInt(dice != null && i < dice.length ? dice[i] : 0);
                }
            }
            case StopForceAtomInfo -> {
                StopForceAtom sfa = tsm.getStopForceAtom();
                if (sfa != null) {
                    sfa.encode(out);
                } else {
                    out.encodeInt(0);
                    out.encodeInt(0);
                    out.encodeInt(0);
                    out.encodeInt(0);
                }
            }
            case MobZoneState -> {
                for (int zoneState : tsm.getMobZoneStates()) {
                    if (zoneState > 0) {
                        out.encodeInt(zoneState);
                    }
                }
                out.encodeInt(0);
            }
            case RadiantOrb -> out.encodeInt(0); // skill id list
            case StackBuff, Trinity -> out.encodeByte(o.mOption);
            case LifeTidal, IgnoreTargetDEF, SharpEyes -> out.encodeInt(o.mOption);
            case ElementalCharge -> {
                out.encodeByte(o.xOption);
                out.encodeShort(o.yOption);
                out.encodeByte(o.uOption);
                out.encodeByte(o.wOption);
            }
            case AntiMagicShell -> {
                out.encodeByte(o.bOption);
                out.encodeInt(o.xOption != 0 ? o.xOption : o.tOption);
            }
            case SmashStack -> {
                out.encodeInt(o.xOption);
                out.encodeInt(o.yOption);
                out.encodeInt(o.tOption);
            }
            case Slow, IgnoreMobpdpR, BdR -> out.encodeByte(o.bOption);
            case DropRIncrease, YetiCook -> {
                out.encodeInt(o.xOption);
                out.encodeByte(o.bOption);
            }
            case PoseType -> {
                out.encodeByte(o.bOption);
                out.encodeByte(o.sOption);
            }
            case Beholder -> out.encodeInt(o.sOption);
            case HiddenHyperLinkMaximization -> {
                out.encodeInt(o.xOption);
                out.encodeInt(o.yOption);
            }
            case SpiritGuard -> out.encodeInt(SPIRIT_GUARD_FLAG);
            case MastemasMark -> out.encodeInt(tsm.getOption(MastemasMark).xOption);
            case BattlePvPHelenaMark -> out.encodeInt(o.cOption);
            case PinkbeanAttackBuff, Stigma -> out.encodeInt(o.bOption);
            case RoyalGuardState -> {
                out.encodeInt(o.bOption);
                out.encodeInt(o.xOption);
            }
            case MichaelSoulLink -> {
                out.encodeInt(o.xOption);
                out.encodeByte(o.bOption);
                out.encodeInt(o.cOption);
                out.encodeInt(o.yOption);
            }
            case RWCylinder -> {
                out.encodeByte(o.bOption);
                out.encodeShort(o.cOption);
                out.encodeByte(o.xOption);
            }
            case RWMagnumBlow -> {
                out.encodeShort(o.bOption);
                out.encodeByte(o.xOption);
            }
            case DarkSight -> {
                out.encodeInt(o.cOption);
                out.encodeInt(o.xOption);
                out.encodeInt(o.yOption);
            }
            case DivineEcho, DemonFrenzy, ShadowSpear -> out.encodeShort(o.xOption);
            case RhoAias -> {
                out.encodeInt(o.xOption);
                out.encodeInt(o.bOption);
                out.encodeInt(o.cOption);
                out.encodeInt(o.yOption);
            }
            case WingsOfGlory, LefBuffMastery, BasicCast, ScarletCast, GustCast, AbyssalCast -> {
                out.encodeInt(o.xOption);
                out.encodeInt(o.cOption);
            }
            case AdvancedBless, ComboCounter, AncientGuidance, AT_Attributes, LW_Nobility, HastyAura, DrainingAura,
                    DarkAura, WeakeningAura, AuraScythe, IceAura, ParashockGuard, DivineForce, IncarnationAura,
                    SerpentScrew, NABrutalPang, Stun, AdrenalinMaximum, RenPlumSwordEx, DarkCloud -> {
                out.encodeInt(o.xOption);
                out.encodeInt(o.yOption);
            }
            case FifthGoddessBless, RevenantDamage, BlueAura, MemoryOfJourneyWZ2 -> {
                out.encodeInt(o.xOption);
                out.encodeInt(o.yOption);
                out.encodeInt(o.zOption);
            }
            case HolySymbol -> {
                out.encodeInt(o.xOption);
                out.encodeInt(o.yOption);
                out.encodeInt(o.zOption);
                out.encodeInt(o.wOption);
                out.encodeByte(o.bOption);
                out.encodeByte(0);
                out.encodeInt(o.pOption);
            }
            case Revenant -> out.encodeInt(o.zOption);
            case RWOverHeat, Larkness -> out.encodeInt(0);
            case DemonMageChainCommand -> out.encodeInt(CHAIN_COMMAND_FLAG);
            case AbyssalLightning -> {
                out.encodeInt(o.xOption);
                out.encodeInt(0);
            }
            // Dawn Shield (client 0x1413FF1BF, its own encoder 0x14140AB01): zigzag varints, the time is what's left (ms)
            case DawnShieldExHP -> {
                out.encodeCompactInt(o.nOption); // shield HP left; the HP bar draws it against max HP
                out.encodeCompactInt((int) Math.max(0, o.getRemainingTime()));
            }
            case DawnShieldWillCare -> {
                out.encodeByte(o.nOption);
                out.encodeCompactInt((int) Math.max(0, o.getRemainingTime()));
            }
            case LamourCarte -> {
                out.encodeInt(o.xOption);
                out.encodeInt(0); // second field unknown
            }
            default -> out.encodeInt(o.xOption);
        }
    }
}
