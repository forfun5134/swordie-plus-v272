package net.swordie.ms.life.mob;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.client.character.skills.SkillStat;
import net.swordie.ms.client.jobs.common.HexaSkillHandler;
import net.swordie.ms.client.jobs.cygnus.NightWalker;
import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.BattleRecordMan;
import net.swordie.ms.connection.packet.MobPool;
import net.swordie.ms.constants.MobConstants;
import net.swordie.ms.constants.SkillConstants;
import net.swordie.ms.enums.BaseStat;
import net.swordie.ms.handlers.executors.EventManager;
import net.swordie.ms.life.mob.skill.BurnedInfo;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.util.FileTime;
import net.swordie.ms.util.Util;

import java.util.*;
import java.util.concurrent.ScheduledFuture;

import static net.swordie.ms.life.mob.MobStat.*;


public class MobTemporaryStat {
	private static final long STUN_COOLDOWN = 60000; // 1 minute: what a boss resists after a plain stun
	/** v272 String.wz, nine skills: "Enemies hit by this will resist stuns for 90 seconds" (bosses and regular monsters). */
	static final long BIND_RESIST = 90000;
	private static final long BIND_TIME = 120000;
	/** Barrier: Spirit Chains: GMS's bind register says 100000 ms for it (at times 102000-105000). */
	private static final long SPIRIT_CHAINS_BIND_TIME = 100000;
	private static final int SPIRIT_CHAINS = 42121001;
	private static final int SUPER_BIND_REGISTER_VALUE = 9;
	private static final int STYX_BIND_REGISTER_VALUE = 11;

	private final TreeMap<MobStat, Option> currentStatVals = new TreeMap<>();
	private final TreeMap<MobStat, Option> newStatVals = new TreeMap<>();
	private final TreeMap<MobStat, Option> removedStatVals = new TreeMap<>();
	private final TreeMap<MobStat, List<Option>> indieStatVals = new TreeMap<>();
	private final Map<Integer, Map<Integer, List<BurnedInfo>>> burnedInfos = new HashMap<>(); // chrId -> skillId -> bis
	private final Map<MobStat, Long> mobStatEndTimes = new HashMap<>(); // mobstat -> long end time

	private Map<BurnedInfo, ScheduledFuture> burnCancelSchedules = new HashMap<>();
	private Map<BurnedInfo, ScheduledFuture> burnSchedules = new HashMap<>();
	private String linkTeam;
	private final List<BindInfo> bindInfos = new ArrayList<>();

	private Mob mob;
	private long stunResistEnd;
	// Separate Incapacitate Skills
	private Map<Integer, Long> stunCooldownMap = new HashMap<>(); // Used for skills that stun and don't share a cooldown with the other stun skills. Example: Critical Bind(Zero)

	public MobTemporaryStat(Mob mob) {
		this.mob = mob;
	}

	public MobTemporaryStat deepCopy() {
		MobTemporaryStat copy = new MobTemporaryStat(getMob());
		for (BurnedInfo bi : getAllBurnedInfos()) {
			copy.addBurnedInfo(bi);
		}
		copy.setLinkTeam(getLinkTeam());
		for (MobStat ms : getCurrentStatVals().keySet()) {
			copy.addStatOptions(ms, getCurrentStatVals().get(ms).deepCopy());
		}
		return copy;
	}

	public Option getNewOptionsByMobStat(MobStat mobStat) {
		return getNewStatVals().getOrDefault(mobStat, null);
	}

	public Option getCurrentOptionsByMobStat(MobStat mobStat) {
		Option option;
		synchronized (currentStatVals) {
			option = getCurrentStatVals().getOrDefault(mobStat, null);
		}
		return option;
	}

	public Option getRemovedOptionsByMobStat(MobStat mobStat) {
		return getRemovedStatVals().getOrDefault(mobStat, null);
	}

	public void encode(OutPacket outPacket) {
		synchronized (newStatVals) {
			// DecodeBuffer(20) + MobStat::DecodeTemporary
			TreeMap<MobStat, Option> map = new TreeMap<>(Comparator.comparingInt(MobStat::getBitPos));
			for (Map.Entry<MobStat, Option> e : getNewStatVals().entrySet()) {
				if (e.getKey().isSent() && e.getValue() != null) {
					map.put(e.getKey(), e.getValue());
				}
			}
			int[] mask = getMaskByCollection(map);
			for (int value : mask) {
				outPacket.encodeInt(value);
			}
			encodeIndieTempStat(outPacket);
			List<MobStat> regular = map.keySet().stream()
					.filter(ms -> !ms.isIndie() && ms.getOrder() != -1)
					.sorted(Comparator.comparingInt(MobStat::getOrder))
					.toList();
			for (MobStat mobStat : regular) {
				Option o = map.get(mobStat);
				outPacket.encodeInt(o.nOption);
				outPacket.encodeInt(o.rOption);
				outPacket.encodeShort(o.tOption / 500);
			}
			Set<BurnedInfo> burnedInfos = getAllBurnedInfos();
			// the fields after the n/r/t block, in MobStat::DecodeTemporary's order
			int1(outPacket, map, PDR, 'c');
			int1(outPacket, map, MDR, 'c');
			int1(outPacket, map, Speed, 'm');
			int1(outPacket, map, Freeze, 'c');
			int1(outPacket, map, BeforeFreeze, 'c');
			int1(outPacket, map, PCounter, 'w');
			int1(outPacket, map, MCounter, 'w');
			if (map.containsKey(PCounter) || map.containsKey(MCounter)) {
				Option o = map.containsKey(PCounter) ? map.get(PCounter) : map.get(MCounter);
				outPacket.encodeInt(o.mOption); // nCounterProb
				outPacket.encodeByte(o.bOption); // bCounterDelay
				outPacket.encodeInt(o.rOption); // nAggroRank
			}
			if (map.containsKey(ReduceFinalDamage)) {
				outPacket.encodeByte(map.get(ReduceFinalDamage).bOption);
				outPacket.encodeInt(map.get(ReduceFinalDamage).xOption);
			}
			ints(outPacket, map, AddDamParty, "wpc");
			ints(outPacket, map, Fatality, "wup");
			int1(outPacket, map, SpiritGate, 'x');
			int1(outPacket, map, Curseweaver, 'x');
			int1(outPacket, map, ElementDarkness, 'x');
			ints(outPacket, map, DeadlyCharge, "pp");
			ints(outPacket, map, Incizing, "wup");
			int1(outPacket, map, BMageDebuff, 'c');
			int1(outPacket, map, BattlePvPHelenaMark, 'c');
			int1(outPacket, map, BattlePvP_Darklord_Explosion, 'c');
			int1(outPacket, map, MultiPMDR, 'c');
			ints(outPacket, map, BahamutLightElemAddDam, "pc");
			int1(outPacket, map, MultiDamSkill, 'c');
			ints(outPacket, map, UmbralBrand, "xyz"); // -DEF%, y, z
			int1(outPacket, map, BuffControl, 'x');
			int1(outPacket, map, BattlePvP_Ryude_Frozen, 'x');
			int1(outPacket, map, Poison, 'x');
			int1(outPacket, map, Ambush, 'x');
			int1(outPacket, map, WindBreakerPinpointPierce, 'x');
			int1(outPacket, map, Suction, 'x'); // char id
			int1(outPacket, map, LWGathering, 'x');
			ints(outPacket, map, Panic, "xy");
			int1(outPacket, map, AfterImage, 'x');
			int1(outPacket, map, Weakness, 'x');
			int1(outPacket, map, Explosion, 'w');
			if (map.containsKey(BurnedInfo)) {
				outPacket.encodeByte(burnedInfos.size());
				for (BurnedInfo bi : burnedInfos) {
					bi.encode(outPacket);
				}
			}
			if (map.containsKey(NewBurnedInfo)) {
				List<Option> values = map.get(NewBurnedInfo).extraOpts;
				outPacket.encodeInt(values.size());
				for (Option o : values) {
					outPacket.encodeInt(o.nOption);
					outPacket.encodeInt(o.cOption); // char id
					outPacket.encodeInt(o.rOption); // skill id
					outPacket.encodeInt(o.mOption); // second skill id
					outPacket.encodeInt(o.xOption);
					outPacket.encodeInt(o.yOption);
					outPacket.encodeInt(o.zOption);
					outPacket.encodeInt(o.tOption);
					outPacket.encodeInt(o.uOption);
					outPacket.encodeInt(0);
					outPacket.encodeInt(1);
					outPacket.encodeInt(1);
				}
			}
			if (map.containsKey(Sleep)) {
				outPacket.encodeByte(map.get(Sleep).nOption);
				outPacket.encodeByte(map.get(Sleep).bOption);
			}
			if (map.containsKey(ExchangeAttack)) {
				outPacket.encodeByte(map.get(ExchangeAttack).bOption);
			}
			if (map.containsKey(ExtraBuffStat)) {
				List<Option> values = map.get(ExtraBuffStat).extraOpts;
				outPacket.encodeByte(!values.isEmpty());
				if (!values.isEmpty()) {
					outPacket.encodeInt(values.get(0).nOption); // nPAD
					outPacket.encodeInt(values.get(0).mOption); // nMAD
					outPacket.encodeInt(values.get(0).xOption); // nPDR
					outPacket.encodeInt(values.get(0).yOption); // nMDR
				}
			}
			if (map.containsKey(LinkTeam)) {
				outPacket.encodeString(getLinkTeam());
			}
			int1(outPacket, map, Unk129, 'x');
			if (map.containsKey(Unk130)) {
				outPacket.encodeLong(map.get(Unk130).xOption);
			}
			int1(outPacket, map, Unk131, 'x');
			int1(outPacket, map, Unk132, 'x');
			int1(outPacket, map, Unk134, 'x');
			int1(outPacket, map, Unk135, 'x');
			if (map.containsKey(OriginDebuff)) {
				outPacket.encodeShort(map.get(OriginDebuff).xOption);
			}
			ints(outPacket, map, SoulExplosion, "nrw");
			ints(outPacket, map, TrueSight, "xyzcpuw");
			if (map.containsKey(Laser)) {
				Option o = map.get(Laser);
				outPacket.encodeInt(o.nOption);
				outPacket.encodeInt(o.rOption);
				outPacket.encodeInt(o.tOption / 500);
				outPacket.encodeInt(o.wOption);
				outPacket.encodeInt(o.uOption);
			}
			ints(outPacket, map, Unk128, "xyz");
			ints(outPacket, map, Unk136, "xy");
			ints(outPacket, map, Unk137, "xyz");
			if (map.containsKey(Unk139)) {
				outPacket.encodeLong(map.get(Unk139).xOption);
			}
			int1(outPacket, map, ChangeMobAction, 'x');
			if (map.containsKey(PatternBarrier)) {
				outPacket.encodeInt(map.get(PatternBarrier).xOption);
				outPacket.encodeInt(map.get(PatternBarrier).yOption);
				outPacket.encodeShort(map.get(PatternBarrier).zOption);
			}
			if (getIndieStatVals().containsKey(IndieAddFinalDamSkill)) {
				List<Option> opts = getIndieStatVals().get(IndieAddFinalDamSkill);
				Option o = opts.isEmpty() ? new Option() : opts.get(opts.size() - 1);
				outPacket.encodeInt(o.xOption);
				outPacket.encodeInt(o.yOption);
				outPacket.encodeInt(o.zOption);
			}
			ints(outPacket, map, CatKnitting, "xy");
			getNewStatVals().clear();
		}
	}

	/**
	 * v271 MOB_STAT_SET stat block: v271 mask bits (V271MobStat), stats v271 doesn't have are left out; AfterImage and
	 * OriginDebuff read one int more.
	 */
	public void encodeV271(OutPacket outPacket) {
		encodeV271(outPacket, false);
	}

	/** Indie stats (v271 bits 0-9) every monster enters with, an empty list each. */
	private static final List<MobStat> ENTER_INDIE_STATS = List.of(IndiePdr, IndieMdr, IndieAddFinalDamSkill, IndieSlow,
			IndieTriangleFormation, IndieSixthTriangleFormation, IndieDummyBuffIcon, IndieAbyssalDarkness, IndieTotalDam,
			IndieTargetPriority);
	/** The other stats every monster enters with: bit 100 and 106 to 128, all zero. */
	private static final List<MobStat> ENTER_DEFAULT_STATS = List.of(Invincible, BurnedInfo, Sleep, ExchangeAttack,
			ExtraBuffStat, LinkTeam, SoulExplosion, TrueSight, Laser, StatResetSkill, Unk128, Unk129, Unk130, Unk131,
			Unk132, OriginDebuff, Unk134, Unk135, Unk136, Unk137, PatternBarrier, Unk139, ShieldGauge, NewBurnedInfo);
	private static final int ENTER_EXPIRY_TICK_MS = 500;
	/** v272 reads a second int for Freeze (0x140e06b6c): milliseconds from now, 0 for none. */
	private static final int FREEZE_NO_END_TIME = 0;
	/** A mob skill's option carries its level above these bits. */
	private static final int MOB_SKILL_ID_BITS = 0xFFFF;

	/** The three entries with an expiry carry minus the server clock, as in the entry packet for stats without an end. */
	private static void addEnterDefaults(Map<MobStat, Option> map) {
		int expiry = (short) (-Util.getCurrentTime() / ENTER_EXPIRY_TICK_MS);
		for (MobStat ms : ENTER_DEFAULT_STATS) {
			if (map.containsKey(ms)) {
				continue;
			}
			Option o = new Option();
			if (ms == Invincible) {
				o.tOption = expiry * ENTER_EXPIRY_TICK_MS;
			} else if (ms == OriginDebuff) {
				o.xOption = expiry;
			} else if (ms == PatternBarrier) {
				o.zOption = expiry;
			}
			map.put(ms, o);
		}
	}

	/**
	 * current: every active stat (MOB_ENTER_FIELD / MOB_CHANGE_CONTROLLER use the same reader); the new stats stay
	 * pending for the next MOB_STAT_SET. Otherwise the new stats, which are then cleared.
	 */
	public void encodeV271(OutPacket outPacket, boolean current) {
		Map<MobStat, Option> source;
		if (current) {
			synchronized (currentStatVals) {
				source = new TreeMap<>(getCurrentStatVals());
			}
		} else {
			source = getNewStatVals();
		}
		synchronized (newStatVals) {
			TreeMap<MobStat, Option> map = new TreeMap<>(Comparator.comparingInt(MobStat::getBitPos));
			for (Map.Entry<MobStat, Option> e : source.entrySet()) {
				if (e.getKey().isSent() && e.getValue() != null && V271MobStat.has(e.getKey())) {
					map.put(e.getKey(), e.getValue());
				}
			}
			if (current) {
				addEnterDefaults(map);
			}
			Set<MobStat> indieStats = new TreeSet<>(Comparator.comparingInt(MobStat::getBitPos));
			for (MobStat ms : getIndieStatVals().keySet()) {
				if (ms.isIndie()) {
					indieStats.add(ms);
				}
			}
			if (current) {
				indieStats.addAll(ENTER_INDIE_STATS);
			}
			List<MobStat> maskStats = new ArrayList<>(map.keySet());
			maskStats.addAll(indieStats);
			for (int value : V271MobStat.mask(maskStats)) {
				outPacket.encodeInt(value);
			}
			encodeIndieTempStat(outPacket, indieStats);
			List<MobStat> regular = map.keySet().stream()
					.filter(ms -> !ms.isIndie() && ms.getOrder() != -1)
					.sorted(Comparator.comparingInt(MobStat::getOrder))
					.toList();
			for (MobStat mobStat : regular) {
				Option o = map.get(mobStat);
				outPacket.encodeInt(o.nOption);
				outPacket.encodeInt(o.rOption);
				outPacket.encodeShort(o.tOption / 500);
			}
			Set<BurnedInfo> burnedInfos = getAllBurnedInfos();
			int1(outPacket, map, PDR, 'c');
			int1(outPacket, map, MDR, 'c');
			int1(outPacket, map, Speed, 'm');
			if (map.containsKey(Freeze)) {
				outPacket.encodeInt(map.get(Freeze).cOption);
				outPacket.encodeInt(FREEZE_NO_END_TIME);
			}
			int1(outPacket, map, BeforeFreeze, 'c');
			int1(outPacket, map, PCounter, 'w');
			int1(outPacket, map, MCounter, 'w');
			if (map.containsKey(PCounter) || map.containsKey(MCounter)) {
				Option o = map.containsKey(PCounter) ? map.get(PCounter) : map.get(MCounter);
				outPacket.encodeInt(o.mOption);
				outPacket.encodeByte(o.bOption);
				outPacket.encodeInt(o.rOption);
			}
			if (map.containsKey(ReduceFinalDamage)) {
				outPacket.encodeByte(map.get(ReduceFinalDamage).bOption);
				outPacket.encodeInt(map.get(ReduceFinalDamage).xOption);
			}
			ints(outPacket, map, AddDamParty, "cwp");
			ints(outPacket, map, Fatality, "wup");
			int1(outPacket, map, SpiritGate, 'x');
			int1(outPacket, map, ElementDarkness, 'x');
			ints(outPacket, map, DeadlyCharge, "pp");
			ints(outPacket, map, Incizing, "wup");
			int1(outPacket, map, BMageDebuff, 'c');
			int1(outPacket, map, BattlePvPHelenaMark, 'c');
			int1(outPacket, map, BattlePvP_Darklord_Explosion, 'c');
			int1(outPacket, map, MultiPMDR, 'c');
			ints(outPacket, map, BahamutLightElemAddDam, "pc");
			int1(outPacket, map, MultiDamSkill, 'c');
			ints(outPacket, map, UmbralBrand, "xyz");
			int1(outPacket, map, BuffControl, 'x');
			int1(outPacket, map, BattlePvP_Ryude_Frozen, 'x');
			int1(outPacket, map, Poison, 'x');
			int1(outPacket, map, Ambush, 'x');
			int1(outPacket, map, Suction, 'x');
			ints(outPacket, map, Panic, "xy");
			if (map.containsKey(AfterImage)) {
				outPacket.encodeInt(map.get(AfterImage).xOption);
				outPacket.encodeInt(0);
			}
			int1(outPacket, map, Weakness, 'x');
			int1(outPacket, map, Explosion, 'w');
			if (map.containsKey(BurnedInfo)) {
				outPacket.encodeByte(burnedInfos.size());
				for (BurnedInfo bi : burnedInfos) {
					bi.encode(outPacket);
				}
			}
			if (map.containsKey(NewBurnedInfo)) {
				List<Option> values = map.get(NewBurnedInfo).extraOpts;
				outPacket.encodeInt(values.size());
				for (Option o : values) {
					outPacket.encodeInt(o.nOption);
					outPacket.encodeInt(o.cOption);
					outPacket.encodeInt(o.rOption);
					outPacket.encodeInt(o.mOption);
					outPacket.encodeInt(o.xOption);
					outPacket.encodeInt(o.yOption);
					outPacket.encodeInt(o.zOption);
					outPacket.encodeInt(o.tOption);
					outPacket.encodeInt(o.uOption);
					outPacket.encodeInt(0);
					outPacket.encodeInt(1);
					outPacket.encodeInt(1);
				}
			}
			if (map.containsKey(Sleep)) {
				outPacket.encodeByte(map.get(Sleep).nOption);
				outPacket.encodeByte(map.get(Sleep).bOption);
			}
			if (map.containsKey(ExchangeAttack)) {
				outPacket.encodeByte(map.get(ExchangeAttack).bOption);
			}
			if (map.containsKey(ExtraBuffStat)) {
				List<Option> values = map.get(ExtraBuffStat).extraOpts;
				outPacket.encodeByte(!values.isEmpty());
				if (!values.isEmpty()) {
					outPacket.encodeInt(values.get(0).nOption);
					outPacket.encodeInt(values.get(0).mOption);
					outPacket.encodeInt(values.get(0).xOption);
					outPacket.encodeInt(values.get(0).yOption);
				}
			}
			if (map.containsKey(LinkTeam)) {
				outPacket.encodeString(getLinkTeam());
			}
			int1(outPacket, map, Unk129, 'x');
			if (map.containsKey(Unk130)) {
				outPacket.encodeLong(map.get(Unk130).xOption);
			}
			int1(outPacket, map, Unk131, 'x');
			int1(outPacket, map, Unk132, 'x');
			int1(outPacket, map, Unk134, 'x');
			int1(outPacket, map, Unk135, 'x');
			if (map.containsKey(OriginDebuff)) {
				outPacket.encodeShort(map.get(OriginDebuff).xOption);
				outPacket.encodeInt(0);
			}
			ints(outPacket, map, SoulExplosion, "nrw");
			ints(outPacket, map, TrueSight, "xyzcpuw");
			if (map.containsKey(Laser)) {
				Option o = map.get(Laser);
				outPacket.encodeInt(o.nOption);
				outPacket.encodeInt(o.rOption);
				outPacket.encodeInt(o.tOption / 500);
				outPacket.encodeInt(o.wOption);
				outPacket.encodeInt(o.uOption);
			}
			ints(outPacket, map, Unk128, "xyz");
			ints(outPacket, map, Unk136, "xy");
			ints(outPacket, map, Unk137, "xyz");
			if (map.containsKey(Unk139)) {
				outPacket.encodeLong(map.get(Unk139).xOption);
			}
			int1(outPacket, map, ChangeMobAction, 'x');
			if (map.containsKey(PatternBarrier)) {
				outPacket.encodeInt(map.get(PatternBarrier).xOption);
				outPacket.encodeInt(map.get(PatternBarrier).yOption);
				outPacket.encodeShort(map.get(PatternBarrier).zOption);
			}
			if (indieStats.contains(IndieAddFinalDamSkill)) {
				List<Option> opts = getIndieStatVals().getOrDefault(IndieAddFinalDamSkill, List.of());
				Option o = opts.isEmpty() ? new Option() : opts.get(opts.size() - 1);
				outPacket.encodeInt(o.xOption);
				outPacket.encodeInt(o.yOption);
				outPacket.encodeInt(o.zOption);
			}
			if (!current) {
				getNewStatVals().clear();
			}
		}
	}

	/** v271 mask of the removed stats plus the indie ones, as getRemovedMask. */
	public int[] getRemovedMaskV271() {
		List<MobStat> stats = new ArrayList<>(getRemovedStatVals().keySet());
		for (MobStat ms : getIndieStatVals().keySet()) {
			if (ms.isIndie()) {
				stats.add(ms);
			}
		}
		return V271MobStat.mask(stats);
	}

	private static int optionField(Option o, char f) {
		return switch (f) {
			case 'n' -> o.nOption;
			case 'r' -> o.rOption;
			case 'c' -> o.cOption;
			case 'm' -> o.mOption;
			case 'w' -> o.wOption;
			case 'p' -> o.pOption;
			case 'u' -> o.uOption;
			case 'x' -> o.xOption;
			case 'y' -> o.yOption;
			case 'z' -> o.zOption;
			default -> throw new IllegalArgumentException("option field " + f);
		};
	}

	private static void int1(OutPacket outPacket, Map<MobStat, Option> map, MobStat ms, char field) {
		if (map.containsKey(ms)) {
			outPacket.encodeInt(optionField(map.get(ms), field));
		}
	}

	private static void ints(OutPacket outPacket, Map<MobStat, Option> map, MobStat ms, String fields) {
		if (map.containsKey(ms)) {
			Option o = map.get(ms);
			for (char f : fields.toCharArray()) {
				outPacket.encodeInt(optionField(o, f));
			}
		}
	}

	public void encodeIndieTempStat(OutPacket outPacket) {
		List<MobStat> indies = getIndieStatVals().keySet().stream()
				.filter(ms -> ms.isIndie() && ms.isSent())
				.sorted(Comparator.comparingInt(MobStat::getBitPos))
				.toList();
		encodeIndieTempStat(outPacket, indies);
	}

	private void encodeIndieTempStat(OutPacket outPacket, Collection<MobStat> indies) {
		int curTime = Util.getCurrentTime();
		for (MobStat ms : indies) {
			List<Option> options = getIndieStatVals().get(ms);
			if (options == null) {
				outPacket.encodeInt(0);
				continue;
			}
			outPacket.encodeInt(options.size());
			for (Option option : options) {
				outPacket.encodeInt(option.rOption);
				outPacket.encodeInt(option.nOption);
				outPacket.encodeInt(option.tStart);
				outPacket.encodeInt(curTime - option.tStart); // elapsedTime
				outPacket.encodeInt(option.tOption);
				outPacket.encodeInt(0); // MValue list
				outPacket.encodeInt(0); // MValue2 list
			}
		}
	}

	private int[] getMaskByCollection(Map<MobStat, Option> map) {
		int[] res = new int[MobStat.LENGTH];

		for (MobStat mobStat : getIndieStatVals().keySet()) {
			if (mobStat.isIndie()) {
				res[mobStat.getPos()] |= mobStat.getVal();
			}
		}

		for (MobStat mobStat : map.keySet()) {
			res[mobStat.getPos()] |= mobStat.getVal();
		}

		OutPacket outPacket = new OutPacket();
		for (int val : res) {
			outPacket.encodeInt(val);
		}
		return res;
	}

	public int[] getNewMask() {
		return getMaskByCollection(getNewStatVals());
	}

	public int[] getCurrentMask() {
		return getMaskByCollection(getCurrentStatVals());
	}

	public int[] getRemovedMask() {
		return getMaskByCollection(getRemovedStatVals());
	}

	public boolean hasNewMobStat(MobStat mobStat) {
		return getNewStatVals().containsKey(mobStat);
	}

	public boolean hasCurrentMobStat(MobStat mobStat) {
		return getCurrentStatVals().containsKey(mobStat);
	}

	public boolean hasAMobStat() {return getCurrentStatVals().size() > 0;}

	public boolean hasCurrentMobStatBySkillId(int skillId) {
		boolean hasStat;
		synchronized (currentStatVals) {
			hasStat = getCurrentStatVals().entrySet().stream().anyMatch(map -> map.getValue().rOption == skillId);
		}
		return hasStat;
	}

	public Option getOptByMobStatAndSkill(MobStat mobStat, int skillId) {
		if (getCurrentOptionsByMobStat(mobStat) != null) {
			for (Map.Entry<MobStat, Option> entry : getCurrentStatVals().entrySet()) {
				if (entry.getKey() == mobStat && entry.getValue().rOption == skillId) {
					return entry.getValue();
				}
			}
		}
		return null;
	}

	public boolean isCrashed() {
		return getCurrentStatVals().keySet().stream().anyMatch(MobStat::isCrash);
	}

	public boolean hasBurnFromSkillAndOwner(int skillID, int ownerCID) {
		return getBurnBySkillAndOwner(skillID, ownerCID) != null;
	}

	private List<BurnedInfo> getBurnsBySkillAndOwner(int skillID, int ownerCID) {
		// a copy under the writers' lock: a burn ending on its own timer removes from these lists
		synchronized (burnedInfos) {
			return new ArrayList<>(burnedInfos.getOrDefault(ownerCID, Collections.emptyMap())
					.getOrDefault(skillID, Collections.emptyList()));
		}
	}

	private int getAmountOfBurnsBySkillAndOwner(int skillID, int ownerCID) {
		return getBurnsBySkillAndOwner(skillID, ownerCID).size();
	}

	/**
	 * Checks if this MTS has a burn skill by a given skillID and owner character id. If the given owner's id is 0,
	 * ignores the given owner id. Takes the first burnedInfo if one exists, null otherwise.
	 *
	 * @param skillID the skill id of which the burn should exist
	 * @param ownerCID the burn skill's owner's id that should match (or 0 if ignored)
	 * @return the BurnedInfo of the burn on this MTS, or null if there is none
	 */
	public synchronized BurnedInfo getBurnBySkillAndOwner(int skillID, int ownerCID) {
		List<BurnedInfo> bis = getBurnsBySkillAndOwner(skillID, ownerCID);
		return bis.size() == 0 ? null : bis.get(0);
	}

	public Set<BurnedInfo> getBurnsFromOwner(int chrId) {
		Set<BurnedInfo> bis = new HashSet<>();
		synchronized (burnedInfos) {
			Map<Integer, List<BurnedInfo>> chrBis = burnedInfos.get(chrId);
			if (chrBis != null) {
				for (List<BurnedInfo> biList : chrBis.values()) {
					bis.addAll(biList);
				}
			}
		}
		return bis;
	}

	public synchronized boolean hasBurnFromOwner(int ownerCID) {
		return getBurnsFromOwner(ownerCID).size() > 0;
	}

	public synchronized boolean hasRemovedMobStat(MobStat mobStat) {
		return getRemovedStatVals().keySet().contains(mobStat);
	}

	public Map<MobStat, Option> getCurrentStatVals() {
		return currentStatVals;
	}

	public TreeMap<MobStat, Option> getNewStatVals() {
		return newStatVals;
	}

	public TreeMap<MobStat, Option> getRemovedStatVals() {
		return removedStatVals;
	}

	public TreeMap<MobStat, List<Option>> getIndieStatVals() {
		return indieStatVals;
	}

	public void removeMobStat(MobStat mobStat) {
		if (mobStat.isIndie()) {
			removeExpiredIndieOptions(mobStat);
		} else {
			synchronized (currentStatVals) {
				var currentOptionsbyMobStat = getCurrentOptionsByMobStat(mobStat);
				if (currentOptionsbyMobStat != null && currentOptionsbyMobStat.chr != null) {
					currentOptionsbyMobStat.chr.getJobHandler().handleRemoveMobStat(mobStat, getMob(), currentOptionsbyMobStat);
				}
				getRemovedStatVals().put(mobStat, getCurrentStatVals().get(mobStat));
				getCurrentStatVals().remove(mobStat);
				getMob().getField().broadcastPacket(statResetPacket(null));
			}
			synchronized (mobStatEndTimes) {
				getMobStatEndTimes().remove(mobStat);
			}
		}
	}

	/** Takes the skill's own entries off an indie stat, so a new one replaces them. */
	public void removeIndieOptionsBySkill(MobStat mobStat, int skillId) {
		synchronized (indieStatVals) {
			List<Option> options = getIndieStatVals().get(mobStat);
			if (options != null) {
				options.removeIf(o -> o.rOption == skillId);
			}
		}
	}

	/** Drops the entries whose time ran out and sends the reset, the stat's remaining entries in it, as GMS does. */
	private void removeExpiredIndieOptions(MobStat mobStat) {
		List<Option> options;
		Option expired = null;
		synchronized (indieStatVals) {
			options = getIndieStatVals().get(mobStat);
			if (options != null) {
				for (Option o : options) {
					if (o.getRemainingTime() <= 0) {
						expired = o;
					}
				}
				options.removeIf(o -> o.getRemainingTime() <= 0);
			}
		}
		synchronized (mobStatEndTimes) {
			if (options == null || options.isEmpty()) {
				getMobStatEndTimes().remove(mobStat);
			} else {
				long next = options.stream().mapToLong(Option::getRemainingTime).min().orElse(0);
				getMobStatEndTimes().put(mobStat, System.currentTimeMillis() + next);
			}
		}
		if (expired == null) {
			return;
		}
		getRemovedStatVals().put(mobStat, expired);
		if (getMob().getField() != null) {
			getMob().getField().broadcastPacket(statResetPacket(null));
		}
		synchronized (indieStatVals) {
			if (options.isEmpty()) {
				getIndieStatVals().remove(mobStat);
			}
		}
	}

	public void removeAllMobStats(boolean sendToClient) {
		for (var ms : getCurrentStatVals().keySet()) {
			var currentOptionsbyMobStat = getCurrentOptionsByMobStat(ms);
			if (currentOptionsbyMobStat != null && currentOptionsbyMobStat.chr != null) {
				currentOptionsbyMobStat.chr.getJobHandler().handleRemoveMobStat(ms, getMob(), currentOptionsbyMobStat);
			}
			getRemovedStatVals().put(ms, getCurrentStatVals().get(ms));
		}

		if (sendToClient && getRemovedStatVals().size() > 0) {
			getMob().getField().broadcastPacket(statResetPacket(null));
		}

		getCurrentStatVals().clear();
		getMobStatEndTimes().clear();
	}

	/**
	 * Adds a new MobStat to this MobTemporaryStat. Will immediately broadcast the reaction to all
	 * clients.
	 * Only works for user skills, not mob skills. For the latter, use {@link
	 * #addMobSkillOptionsAndBroadCast(MobStat, Option)}.
	 *
	 * @param chr
	 * 		The character that applies the MobStat
	 * @param mobStat
	 * 		The MobStat to add.
	 * @param option
	 */
	public void addStatOptionsAndBroadcast(Char chr, MobStat mobStat, Option option) {
		addStatOptionsAndBroadcast(chr, mobStat, option, (short) 0);
	}

	private static boolean isMarkOfDarkness(MobStat mobStat, Option option) {
		return mobStat == ElementDarkness || (mobStat == BurnedInfo && option.rOption == NightWalker.DARK_ELEMENTAL);
	}

	public void addStatOptionsAndBroadcast(Char chr, MobStat mobStat, Option option, short delay) {
		if (chr != null && mobStat.isMobStun() && getMob().getMobInfo().isMoveStopImmune()) {
			chr.write(MobPool.stunImmuneMessage(getMob()));
			return;
		}
		if (chr != null && chr.getJobHandler() != null) {
			option.chr = chr;
			chr.getJobHandler().handleApplyMobStat(getMob(), mobStat, option);
		}
		if (chr != null && mobStat == AddDamParty && option.cOption == 0) {
			option.cOption = chr.getId(); // the reference sends the caster's id here
		}
		addStatOptions(mobStat, option);
		if (mobStat.isCrash()) {
			mob.getField().broadcastPacket(MobPool.timeResist(getMob().getObjectId(), option));
		}
		boolean followed = mobStat.isSent() && (hasCurrentMobStat(mobStat) || mobStat.isIndie())
				&& mobStat != AddDamParty && mobStat != UmbralBrand && !mobStat.isIndie() && !isMarkOfDarkness(mobStat, option);
		if (followed && mobStat == Freeze) {
			mob.getField().broadcastPacket(bindRegisterPacket(chr, mobStat, option));
			mob.getField().broadcastPacket(MobPool.freezeEffect(getMob()));
		}
		mob.getField().broadcastPacket(statSetPacket(delay));
		// GMS v272 sends no bind register for a mob skill's stat (never one with caster 0)
		if (!followed || mobStat == Freeze || chr == null) {
			return;
		}
		// the reference follows every other stat set with these
		mob.getField().broadcastPacket(MobPool.affected(getMob(), bindSkillId(chr, option), 5, true, (short) 0));
		mob.getField().broadcastPacket(bindRegisterPacket(chr, mobStat, option));
	}

	private static int bindSkillId(Char chr, Option option) {
		return chr != null ? option.rOption : option.rOption & MOB_SKILL_ID_BITS;
	}

	/** How long the bind register says a bind lasts: the cooldown a super bind gives, else the skill's own, else the default. */
	static long bindTime(int skillId, long cooldown) {
		if (cooldown > 0) {
			return cooldown;
		}
		return skillId == SPIRIT_CHAINS ? SPIRIT_CHAINS_BIND_TIME : BIND_TIME;
	}

	private OutPacket bindRegisterPacket(Char chr, MobStat mobStat, Option option) {
		int skillId = bindSkillId(chr, option);
		int value = 0, unk = 0;
		if (mobStat == Stun || mobStat == Freeze) {
			value = option.nOption;
		} else if (mobStat == MagicCrash) {
			value = 6;
		} else if (mobStat == Smite) {
			value = 1;
			unk = 720;
		}
		List<BindInfo> binds;
		synchronized (bindInfos) {
			long now = System.currentTimeMillis();
			int charId = chr != null ? chr.getId() : 0;
			// one entry per caster and skill: re-applying a stat refreshes it (it grew by one per hit before)
			bindInfos.removeIf(bi -> bi.endTime() <= now || (bi.charId() == charId && bi.skillId() == skillId));
			boolean superBind = SkillData.getSuperBind(skillId) != null;
			boolean styx = skillId == HexaSkillHandler.SOL_HECATE_STYX_BIND;
			if (superBind) {
				value = SUPER_BIND_REGISTER_VALUE;
			} else if (styx) {
				value = STYX_BIND_REGISTER_VALUE;
			}
			long bindTime = bindTime(skillId, (superBind || styx) && option.mobStunSkillCooldown > 0 ? option.mobStunSkillCooldown : 0);
			bindInfos.add(new BindInfo(charId, value, skillId, unk, now + bindTime));
			binds = new ArrayList<>(bindInfos);
		}
		return MobPool.bindRegister(getMob(), binds);
	}

	public record BindInfo(int charId, int value, int skillId, int unk, long endTime) {
	}

	/**
	 * Adds a new MobStat to this MobTemporary stat. Will immediately broadcast the reaction to all
	 * clients.
	 * Only works for mob skills, not user skills. For the latter, use {@link
	 * #addStatOptionsAndBroadcast(Char, MobStat, Option)}.
	 *
	 * @param mobStat
	 * 		The MobStat to add.
	 * @param o
	 * 		The option that contains the values of the stat.
	 */
	public void addMobSkillOptionsAndBroadCast(MobStat mobStat, Option o) {
		addMobSkillOptionsAndBroadCast(mobStat, o, (short) 0);
	}

	public void addMobSkillOptionsAndBroadCast(MobStat mobStat, Option o, short delay) {
		o.rOption |= o.slv << 16; // mob skills are encoded differently: not an int, but short (skill ID), then short (slv).
		addStatOptionsAndBroadcast(null, mobStat, o, delay);
	}

	public void addStatOptions(MobStat mobStat, Option option) {
		var skillId = option.rOption;
		if (mobStat.isMobStun() && MobConstants.isDivingBoss(getMob().getTemplateId())) {
			return; // a stun mid-dive would leave the body frozen above ground, so these bosses ignore stuns
		}
		if (mobStat.isMobStun()) {
			if (!SkillConstants.isSeparateIncapacitateSkillId(skillId)) { // Share cooldown with multiple stun skills
				if (cannotBeStunned()) {
					return;
				} else {
					startStunResist(skillId);
				}
			} else { // Separate Cooldown for some stun skills
				if (canByStunnedBySkill(skillId)) {
					addStunCooldown(skillId, option.mobStunSkillCooldown);
				} else {
					return;
				}
			}
		}

		if (!option.isInMillis()) {
			option.tOption *= 1000;
			option.setInMillis(true);
		}
		int tAct = option.tOption;
		if (mobStat.isIndie()) {
			synchronized (indieStatVals) {
				getIndieStatVals().computeIfAbsent(mobStat, k -> new ArrayList<>()).add(option);
			}
		} else {
			synchronized (newStatVals) {
				getNewStatVals().put(mobStat, option);
			}
			synchronized (currentStatVals) {
				getCurrentStatVals().put(mobStat, option);
			}
		}
		if (tAct > 0 && mobStat != BurnedInfo) {
			long end = System.currentTimeMillis() + tAct;
			synchronized (mobStatEndTimes) {
				if (mobStat.isIndie()) {
					getMobStatEndTimes().merge(mobStat, end, Math::min);
				} else {
					getMobStatEndTimes().put(mobStat, end);
				}
			}
		}
	}

	/**
	 * One of the nine skills whose String.wz text promises it makes any mob resist stuns and binds for 90 s. Any other
	 * stun or freeze does that only to a boss, for 60 s: GMS stuns and freezes the same ordinary mob again within
	 * seconds (Kaiser Skills, Angelic Buster and 42 other re-sets on GMS).
	 */
	private void startStunResist(int skillId) {
		long resist = SkillConstants.givesStunResist(skillId) ? BIND_RESIST
				: getMob().isBoss() ? STUN_COOLDOWN : 0;
		stunResistEnd = resist > 0 ? System.currentTimeMillis() + resist : 0;
	}

	private boolean cannotBeStunned() {
		return stunResistEnd > System.currentTimeMillis();
	}


	public Set<BurnedInfo> getAllBurnedInfos() {
		Set<BurnedInfo> bis = new HashSet<>();
		synchronized (burnedInfos) {
			for (Map<Integer, List<BurnedInfo>> chrBis : getBurnedInfos().values()) {
				for (List<BurnedInfo> biList : chrBis.values()) {
					bis.addAll(biList);
				}
			}
		}
		return bis;
	}

	public Map<Integer, Map<Integer, List<BurnedInfo>>> getBurnedInfos() {
		return burnedInfos;
	}

	public String getLinkTeam() {
		return linkTeam;
	}

	public void setLinkTeam(String linkTeam) {
		this.linkTeam = linkTeam;
	}

	/** No stat bit in the next MOB_STAT_SET: no new stat the v271 mask has and no indie stat. */
	public boolean isNewMaskEmpty() {
		return getNewStatVals().keySet().stream().noneMatch(ms -> ms.isSent() && V271MobStat.has(ms))
				&& getIndieStatVals().keySet().stream().noneMatch(MobStat::isIndie);
	}

	public boolean hasNewMovementAffectingStat() {
		return getNewStatVals().keySet().stream().anyMatch(MobStat::isMovementAffectingStat)
				|| getIndieStatVals().keySet().stream().anyMatch(MobStat::isMovementAffectingStat);
	}

	public boolean hasCurrentMovementAffectingStat() {
		return getCurrentStatVals().keySet().stream().anyMatch(MobStat::isMovementAffectingStat);
	}

	public boolean hasRemovedMovementAffectingStat() {
		return getRemovedStatVals().keySet().stream().anyMatch(MobStat::isMovementAffectingStat);
	}

	public OutPacket statSetPacket(short delay) {
		if (hasNewMovementAffectingStat() || isNewMaskEmpty()) {
			getMob().addMovementStatChange();
		}
		if (changesCalcDamage(getNewStatVals().keySet())) {
			getMob().nextCalcDamageIndex();
		}
		return MobPool.statSet(getMob(), delay);
	}

	public OutPacket statResetPacket(Set<BurnedInfo> burns) {
		if (hasRemovedMovementAffectingStat()) {
			getMob().addMovementStatChange();
		}
		if (changesCalcDamage(getRemovedStatVals().keySet())) {
			getMob().nextCalcDamageIndex();
		}
		return MobPool.statReset(getMob(), burns);
	}

	/** GMS raises the mob's calcDamageStatIndex on every set or reset except one of only these stats. */
	private static final Set<MobStat> KEEPS_CALC_DAMAGE_INDEX = EnumSet.of(MobStat.PowerUp, MobStat.Invincible,
			MobStat.Poison, MobStat.DodgeBodyAttack, MobStat.OriginDebuff, MobStat.AfterImage, MobStat.BeforeFreeze);

	static boolean changesCalcDamage(Collection<MobStat> stats) {
		return stats.isEmpty() || !KEEPS_CALC_DAMAGE_INDEX.containsAll(stats);
	}

	public Map<MobStat, Long> getMobStatEndTimes() {
		return mobStatEndTimes;
	}

	public Mob getMob() {
		return mob;
	}

	public void setMob(Mob mob) {
		this.mob = mob;
	}

	public void clear() {
		for (ScheduledFuture t : new HashSet<>(getBurnSchedules().values())) {
			EventManager.stopTimer(t);
		}
		getBurnSchedules().clear();
		for (ScheduledFuture t : new HashSet<>(getBurnCancelSchedules().values())) {
			EventManager.stopTimer(t);
		}
		getBurnCancelSchedules().clear();
		getMobStatEndTimes().clear();
		synchronized (currentStatVals) {
			var mobStats = new HashSet<>(getCurrentStatVals().keySet());
			mobStats.forEach(this::removeMobStat);
		}
		getStunCooldownMap().clear();
	}

	public void createAndAddBurnedInfo(Char chr, Skill skill) {
		createAndAddBurnedInfo(chr, skill.getSkillId(), skill.getCurrentLevel());
	}

	public void createAndAddBurnedInfo(Char chr, int skillId, int slv) {
		createAndAddBurnedInfo(chr, skillId, slv, 1);
	}

	public void createAndAddBurnedInfo(Char chr, int skillId, int slv, int maxDotStacks) {
		SkillInfo si = SkillData.getSkillInfoOrLog(skillId, "burn");
		if (si == null) {
			return;
		}
		int dotDmg = si.getValue(SkillStat.dot, slv);
		int dotInterval = si.getValue(SkillStat.dotInterval, slv);
		if (dotInterval <= 0) {
			dotInterval = 1;
		}
		if (maxDotStacks <= 0) {
			maxDotStacks = 1;
		}
		int dotTime = si.getValue(SkillStat.dotTime, slv);

		// DoT Duration Multiplier
		dotTime = (int) (dotTime * chr.getTotalStat(BaseStat.dotBuffTimeR) / 100D);

		createAndAddBurnedInfo(chr, mob, skillId, slv, dotDmg, dotInterval, dotTime, maxDotStacks);
	}

	public void createAndAddBurnedInfo(Char chr, int skillId, int slv, int maxDotStacks, int dotDmg) {
		SkillInfo si = SkillData.getSkillInfoOrLog(skillId, "burn");
		if (si == null) {
			return;
		}
		int dotInterval = si.getValue(SkillStat.dotInterval, slv);
		if (dotInterval <= 0) {
			dotInterval = 1;
		}
		if (maxDotStacks <= 0) {
			maxDotStacks = 1;
		}
		int dotTime = si.getValue(SkillStat.dotTime, slv);

		// DoT Duration Multiplier
		dotTime = (int) (dotTime * chr.getTotalStat(BaseStat.dotBuffTimeR) / 100D);

		createAndAddBurnedInfo(chr, mob, skillId, slv, dotDmg, dotInterval, dotTime, maxDotStacks);
	}

	/**
	 * Creates a BurnedInfo from the given arguments. Will go until a max amount of stacks, and will override the oldest
	 * BurnedInfo if the max is reached.
	 *
	 * @param chr The Char who is the creator of the BurnedInfo
	 * @param skillId the skillId of the used skill
	 * @param slv the slv of the used skill
	 * @param dotDmg the damage % of the skill
	 * @param dotInterval the interval (seconds) of the DoT
	 * @param dotTime the amount of time the DoT takes
	 * @param maxDotStacks the max amount of DoT stacks of one skillId + chr combination
	 */
	public void createAndAddBurnedInfo(Char chr, Mob mob, int skillId, int slv, int dotDmg, int dotInterval, int dotTime, int maxDotStacks) {
		int charId = chr.getId();
		List<BurnedInfo> bis = getBurnsBySkillAndOwner(skillId, chr.getId());
		int time = dotTime * 1000;
		BurnedInfo bi = new BurnedInfo();
		bi.setCharacterId(charId);
		bi.setChr(chr);
		bi.setSkillId(skillId);
		bi.setDamage(chr.getDamageCalc().calcDotDamage(mob, skillId, slv, dotDmg));
		bi.setInterval(dotInterval < 10 ? dotInterval * 1000 : dotInterval);
		bi.setDotCount(time / bi.getInterval());
		bi.setAttackDelay(0);
		bi.setDotTickIdx(0);
		bi.setDotTickDamR(0); //damage added for every tick
		bi.setDotAnimation(bi.getAttackDelay() + bi.getInterval() + time);
		bi.setStartTime(Util.getCurrentTimeLong());
		bi.setLastUpdate(Util.getCurrentTimeLong());
		bi.setEnd(Util.getCurrentTimeLong() + time);

		//Handle fixed damage mobs
		if(getMob().getMobInfo().getFixedDamage() != 0){
			bi.setDamage(getMob().getMobInfo().getFixedDamage());
		}

		long damage = bi.getDamage();
		if (bis != null && !bis.isEmpty() && bis.size() >= maxDotStacks) {
			// refresh the oldest in place: replacing it restarted the tick timer on every hit (so fast attacks never
			// let it tick) and the reset sent for it made the client drop the mob's other burns
			refreshBurnedInfo(bis.get(0), chr, damage, time);
			return;
		}
		addBurnedInfo(bi);
		Option o = new Option();
		o.nOption = 0;
		o.rOption = skillId;
		o.chr = chr;
		addStatOptionsAndBroadcast(chr, MobStat.BurnedInfo, o);
		ScheduledFuture sf = EventManager.addEvent(() -> removeBurnedInfo(bi, true), time);
		ScheduledFuture burn = EventManager.addFixedRateEvent(
				() -> getMob().damage(chr, damage), bi.getAttackDelay() + bi.getInterval(), bi.getInterval(), bi.getDotCount());
		getBurnCancelSchedules().put(bi, sf);
		getBurnSchedules().put(bi, burn);
	}

	/**
	 * Restarts a burn's duration without moving its tick phase, then sends the full burn list again (a SET replaces
	 * the client's list, so no reset is needed).
	 */
	private void refreshBurnedInfo(BurnedInfo bi, Char chr, long damage, int time) {
		long now = Util.getCurrentTimeLong();
		int interval = Math.max(1, bi.getInterval());
		long elapsed = now - bi.getStartTime() - bi.getAttackDelay();
		long nextTick = elapsed < 0 ? interval - elapsed : interval - (elapsed % interval);
		ScheduledFuture oldCancel = getBurnCancelSchedules().remove(bi);
		ScheduledFuture oldBurn = getBurnSchedules().remove(bi);
		if (oldCancel != null) {
			oldCancel.cancel(false);
		}
		if (oldBurn != null) {
			oldBurn.cancel(false);
		}
		int ticks = nextTick > time ? 0 : (int) ((time - nextTick) / interval) + 1;
		bi.setDamage(damage);
		bi.setStartTime(now - (interval - nextTick));
		bi.setLastUpdate(now);
		bi.setEnd(now + time);
		bi.setDotCount(ticks);
		bi.setDotAnimation(bi.getAttackDelay() + interval + time);
		Option o = new Option();
		o.nOption = 0;
		o.rOption = bi.getSkillId();
		o.chr = chr;
		addStatOptionsAndBroadcast(chr, MobStat.BurnedInfo, o);
		getBurnCancelSchedules().put(bi, EventManager.addEvent(() -> removeBurnedInfo(bi, true), time));
		if (ticks > 0) {
			getBurnSchedules().put(bi, EventManager.addFixedRateEvent(
					() -> getMob().damage(chr, damage), nextTick, interval, ticks));
		}
	}

	private void addBurnedInfo(BurnedInfo bi) {
		int chrId = bi.getCharacterId();
		int skillId = bi.getSkillId();
		synchronized (burnedInfos) {
			if (!burnedInfos.containsKey(chrId)) {
				burnedInfos.put(chrId, new HashMap<>());
			}
			Map<Integer, List<BurnedInfo>> chrBis = burnedInfos.get(chrId);
			if (!chrBis.containsKey(skillId)) {
				chrBis.put(skillId, new ArrayList<>());
			}
			List<BurnedInfo> bis = chrBis.get(skillId);
			bis.add(bi);
			for (int i = 0; i < bis.size(); i++) {
				bis.get(i).setSuperPos(i);
			}
		}
	}

	/**
	 * Removes a BurnedInfo from this MTS, removes its schedules, notifies the Char of its damage, and broadcasts the
	 * changes to the Field.
	 *
	 * @param burnedInfo the BurnedInfo to delete
	 * @param fromSchedule whether or not this BurnedInfo was deleted according to its schedule
	 */
	public void removeBurnedInfo(BurnedInfo burnedInfo, boolean fromSchedule) {
		Char chr = burnedInfo.getChr();
		removeBurnedInfo(burnedInfo); // removes it properly from the inner list (thread safe)
		getRemovedStatVals().put(BurnedInfo, getCurrentOptionsByMobStat(BurnedInfo));
		if (getBurnedInfos().size() == 0) {
			synchronized (currentStatVals) {
				getCurrentStatVals().remove(BurnedInfo);
			}
		}
		// the client removes every burn that matches a listed record (all keys are 0), so list only the removed one;
		// listing the remaining burns made the client drop them
		getMob().getField().broadcastPacket(statResetPacket(Set.of(burnedInfo)));
		Option current = getCurrentOptionsByMobStat(BurnedInfo);
		if (current != null && hasBurnFromSkillAndOwner(burnedInfo.getSkillId(), burnedInfo.getCharacterId())) {
			// other stacks of the same skill were matched too: send the list again
			synchronized (newStatVals) {
				getNewStatVals().put(BurnedInfo, current);
			}
			getMob().getField().broadcastPacket(statSetPacket((short) 0));
		}
		if (chr.isBattleRecordOn()) {
			int count = Math.min(
					burnedInfo.getDotCount(),
					(int) ((Util.getCurrentTimeLong() - burnedInfo.getStartTime()) / burnedInfo.getInterval())
			);
			chr.write(BattleRecordMan.dotDamageInfo(burnedInfo, count));
		}
		if (!fromSchedule && getBurnCancelSchedules().get(burnedInfo) != null) {
			getBurnCancelSchedules().get(burnedInfo).cancel(true);
			getBurnSchedules().get(burnedInfo).cancel(true);
		}
		getBurnCancelSchedules().remove(burnedInfo);
		getBurnSchedules().remove(burnedInfo);

		chr.getJobHandler().handleRemoveMobStat(BurnedInfo, getMob(), null);
	}


	public void removeBurnedInfoFromChr(Char chr, boolean fromSchedule) {
		Set<BurnedInfo> bis = getBurnsFromOwner(chr.getId());
		for (var burnedInfo : bis) {
			removeBurnedInfo(burnedInfo); // removes it properly from the inner list (thread safe)
		}
		getRemovedStatVals().put(BurnedInfo, getCurrentOptionsByMobStat(BurnedInfo));
		if (getBurnedInfos().size() == 0) {
			synchronized (currentStatVals) {
				getCurrentStatVals().remove(BurnedInfo);
			}
		}
		getMob().getField().broadcastPacket(statResetPacket(bis));
		for (var burnedInfo : bis) {
			if (chr.isBattleRecordOn()) {
				int count = Math.min(
						burnedInfo.getDotCount(),
						(int) ((Util.getCurrentTimeLong() - burnedInfo.getStartTime()) / burnedInfo.getInterval())
				);
				chr.write(BattleRecordMan.dotDamageInfo(burnedInfo, count));
			}

			if (!fromSchedule && getBurnCancelSchedules().get(burnedInfo) != null) {
				getBurnCancelSchedules().get(burnedInfo).cancel(true);
				getBurnSchedules().get(burnedInfo).cancel(true);
			}
			getBurnCancelSchedules().remove(burnedInfo);
			getBurnSchedules().remove(burnedInfo);
		}

		chr.getJobHandler().handleRemoveMobStat(BurnedInfo, getMob(), null);
	}


	/**
	 * Removes a BurnedInfo from a Char's burnedinfo list. Ensures the containing map/lists are removed if their size
	 * reaches 0.
	 *
	 * @param burnedInfo the BurnedInfo to remove
	 */
	private void removeBurnedInfo(BurnedInfo burnedInfo) {
		int chrId = burnedInfo.getCharacterId();
		int skillId = burnedInfo.getSkillId();
		synchronized (burnedInfos) {
			Map<Integer, List<BurnedInfo>> chrBis = getBurnedInfos().get(chrId);
			if (chrBis != null && chrBis.containsKey(skillId)) {
				List<BurnedInfo> bis = chrBis.get(skillId);
				bis.remove(burnedInfo);
				if (bis.size() == 0) {
					chrBis.remove(skillId);
				}
			}
			if (chrBis != null && chrBis.size() == 0) {
				getBurnedInfos().remove(chrId);
			}
		}
	}

	public Map<BurnedInfo, ScheduledFuture> getBurnCancelSchedules() {
		return burnCancelSchedules;
	}

	public Map<BurnedInfo, ScheduledFuture> getBurnSchedules() {
		return burnSchedules;
	}

	public void removeBuffs() {
		removeMobStat(PowerUp);
		removeMobStat(MagicUp);
		removeMobStat(PGuardUp);
		removeMobStat(MGuardUp);
		removeMobStat(PImmune);
		removeMobStat(MImmune);
		removeMobStat(PCounter);
		removeMobStat(MCounter);
		if (hasCurrentMobStat(ACC) && getCurrentOptionsByMobStat(ACC).nOption > 0) {
			removeMobStat(ACC);
		}
		if (hasCurrentMobStat(EVA) && getCurrentOptionsByMobStat(EVA).nOption > 0) {
			removeMobStat(EVA);
		}
		getMob().getField().broadcastPacket(statResetPacket(null));
	}

	public void removeBurnedInfosByChr(Char chr) {
		removeBurnedInfoFromChr(chr, false);
		getMob().getField().broadcastPacket(MobPool.burnedInfoRemove(getMob().getObjectId(), Collections.singletonList(chr)));
	}

	public Map<Integer, Long> getStunCooldownMap() {
		return stunCooldownMap;
	}

	public void setStunCooldownMap(Map<Integer, Long> stunCooldownMap) {
		this.stunCooldownMap = stunCooldownMap;
	}

	public long getStunCooldownBySkill(int skillId) {
		return getStunCooldownMap().getOrDefault(skillId, 0L);
	}

	public boolean canByStunnedBySkill(int skillId) {
		return getStunCooldownBySkill(skillId) < Util.getCurrentTimeLong();
	}

	public void addStunCooldown(int skillId, int cooldownMS) {
		getStunCooldownMap().put(skillId, Util.getCurrentTimeLong() + cooldownMS);
	}

	public boolean hasInvincibilityStat() {
		return hasCurrentMobStat(Invincible);
	}

	public void update() {
		var toRemove = new HashSet<MobStat>();
		synchronized (mobStatEndTimes) {
			for (var entry : getMobStatEndTimes().entrySet()) {
				var mobStat = entry.getKey();
				var endTime = entry.getValue();
				if (FileTime.isExpired(endTime)) {
					toRemove.add(mobStat);
				}
			}
		}
		toRemove.forEach(this::removeMobStat);
	}
}
