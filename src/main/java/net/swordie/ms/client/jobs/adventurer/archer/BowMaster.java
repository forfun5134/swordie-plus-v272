package net.swordie.ms.client.jobs.adventurer.archer;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.info.HitInfo;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.client.character.skills.SkillStat;
import net.swordie.ms.client.character.skills.atom.forceatom.ForceAtom;
import net.swordie.ms.client.character.skills.debuff.DebuffInfo;
import net.swordie.ms.client.character.skills.debuff.DebuffUtil;
import net.swordie.ms.client.character.skills.info.*;
import net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.packet.Effect;
import net.swordie.ms.connection.packet.UserPacket;
import net.swordie.ms.connection.packet.UserRemote;
import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.constants.JobConstants;
import net.swordie.ms.constants.SkillConstants;
import net.swordie.ms.enums.BaseStat;
import net.swordie.ms.enums.ForceAtomEnum;
import net.swordie.ms.handlers.executors.EventManager;
import net.swordie.ms.life.AffectedArea;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.life.mob.MobStat;
import net.swordie.ms.life.mob.MobTemporaryStat;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.util.Position;
import net.swordie.ms.util.Rect;
import net.swordie.ms.util.Util;
import net.swordie.ms.world.field.Field;

import java.util.*;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

import static net.swordie.ms.client.character.skills.SkillStat.*;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.*;

public class BowMaster extends Archer {
    public static final int ZEPHYR_SHIELD = 3111020;
    public static final int FINAL_ATTACK_BOW = 3100001;
    public static final int QUIVER_CARTRIDGE = 3101009;
    public static final int QUIVER_CARTRIDGE_ATOM = 3100010;


    public static final int PHOENIX = 3111005;
    public static final int BLINK_SHOT = 3111017;
    public static final int FOCUSED_FURY = 3110012;
    public static final int MORTAL_BLOW_BOW = 3110001;
    public static final int ARROW_PLATTER = 3111013;
    public static final int ARROW_PLATTER_TURRET = 95001000; // placed down arrow platter
    public static final int EVASION_BOOST = 3110007;
    public static final int COVERING_FIRE = 3101008;


    public static final int HURRICANE = 3121020;
    public static final int SHARP_EYES_BOW = 3121002;
    public static final int SHARP_EYES_BOW_PERSIST = 3120043;
    public static final int SHARP_EYES_BOW_GUARDBREAK = 3120044;
    public static final int SHARP_EYES_BOW_CRITICAL_CHANCE = 3120045;
    public static final int ENCHANTED_QUIVER = 3120022; // passive, adds Blood Arrows
    public static final int ENCHANTED_QUIVER_ATOM = 3120017;
    public static final int HEXA_ARROW_STREAM = 3141002;
    public static final int HEXA_ARROW_STREAM_ENHANCED = 3141003; // hidden, holds the cooltime
    public static final int HEXA_ARROW_BLASTER = 3141004;
    public static final int HEXA_QUIVER_CARTRIDGE = 3141005;
    public static final int HEXA_QUIVER_CARTRIDGE_ATOM = 3140006;
    public static final int MAPLE_WARRIOR_BOW = 3121000;
    public static final int HEROS_WILL_BM = 3121009;
    public static final int EPIC_ADVENTURE_BOW = 3121053;
    public static final int ADVANCED_FINAL_ATTACK_BOW = 3120008;
    public static final int ARMOR_BREAK = 3120018;
    public static final int CONCENTRATION = 3121054;
    public static final int GRITTY_GUST = 3121052;


    // V skills
    public static final int STORM_OF_ARROWS = 400031002;
    public static final int STORM_OF_ARROWS_AA = 400030002;
    public static final int INHUMAN_SPEED = 400031020;
    public static final int INHUMAN_SPEED_2 = 400031021;
    public static final int QUIVER_BARRAGE = 400031028;
    public static final int QUIVER_BARRAGE_ATOM = 400031029;
    public static final int VICIOUS_SHOT = 400031023;
    private static final int BARRAGE_ARROW_REQUEST_BYTES = 25;
    private static final int BARRAGE_FIRST_IMPACT = 1;
    private static final int BARRAGE_SECOND_IMPACT_MIN = 5, BARRAGE_SECOND_IMPACT_MAX = 6;
    private static final int BARRAGE_ANGLE_MIN = 265, BARRAGE_ANGLE_MAX = 274;
    private static final int BARRAGE_DELAY_MIN = 30, BARRAGE_DELAY_MAX = 59;
    /** GMS: the client's arrow requests of one volley come about 115 ms apart. */
    private static final int BARRAGE_ARROW_SPACING_MS = 115;
    /** FieldAttackObjInfo templates: 1 fires Arrow Blaster 95001000, 19 fires HEXA Arrow Blaster 95001016. */
    public static final int ARROW_BLASTER_TURRET = 1, HEXA_ARROW_BLASTER_TURRET = 19;
    public static final int SILHOUETTE_MIRAGE = 400031053;
    public static final int SILHOUETTE_MIRAGE_ATTACK = 400031054;
    public static final int HEXA_PHOENIX = 3141012; // HEXA Phoenix
    public static final int HEXA_GRITTY_GUST = 3141015; // HEXA Gritty Gust


    private static final int PHOENIX_STUN_SEC = 3; // hardcode-ok: time is the summon's

    private static final int FOCUSED_FURY_MAX = 100;
    private static final Set<Integer> NOT_DIRECT_ATTACKS = Set.of(FINAL_ATTACK_BOW, ADVANCED_FINAL_ATTACK_BOW,
            QUIVER_CARTRIDGE_ATOM, ENCHANTED_QUIVER_ATOM, HEXA_QUIVER_CARTRIDGE_ATOM, STORM_OF_ARROWS_AA,
            QUIVER_BARRAGE_ATOM, SILHOUETTE_MIRAGE_ATTACK, SkillConstants.LEVEL_UP_DAMAGE_SKILL_ID);

    private long lastFocusedFury;
    private int inhumanSpeedCounter = 0;
    private int quiverBarrageVolleys = 0;
    private ScheduledFuture silhouetteMirageTimer;

    public static final int[] handledAttacks = new int[] {
            STORM_OF_ARROWS,
            STORM_OF_ARROWS_AA,
            INHUMAN_SPEED,
            INHUMAN_SPEED_2,
            QUIVER_BARRAGE,
            QUIVER_BARRAGE_ATOM,
            SILHOUETTE_MIRAGE,
            SILHOUETTE_MIRAGE_ATTACK,
    };


    public BowMaster(Char chr) {
        super(chr);
    }


    @Override
    public boolean isHandlerOfJob(short id) {
        return JobConstants.isBowMaster(id);
    }


    public void createInhumanSpeedForceAtom(int mobId) {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        Mob mob = (Mob) chr.getField().getLifeByObjectID(mobId);
        if (!chr.hasSkill(INHUMAN_SPEED)
                || (tsm.getOptByCTSAndSkill(ExtraSkillCTS, INHUMAN_SPEED) == null && tsm.getOptByCTSAndSkill(ExtraSkillCTS, INHUMAN_SPEED_2) == null)
                || mob == null) {
            return;
        }

        int randomfImpact = new Random().nextInt(1) + 35;
        int randomsImpact = new Random().nextInt(1) + 5;

        ForceAtomEnum fae = ForceAtomEnum.INHUMAN_SPEED;
        ForceAtomInfo forceAtomInfo = new ForceAtomInfo(chr.getNewForceAtomKey(), fae.getInc(), randomfImpact, randomsImpact,
                chr.isLeft() ? 270 : 90, 0, Util.getCurrentTime(), 1, 0,
                new Position());
        chr.createForceAtom(new ForceAtom(chr.getId(), fae, mob.getObjectId(), INHUMAN_SPEED_2, forceAtomInfo));
    }

    /**
     * The cartridge is loaded with Magic Arrows on the first attack, buff icon included (Skill.wz notRemoved); the
     * skill key only swaps the arrowheads after that.
     */
    void loadQuiverCartridge(TemporaryStatManager tsm) {
        if (tsm.hasStat(QuiverCatridge)) {
            return;
        }
        int skillId = chr.hasSkill(HEXA_QUIVER_CARTRIDGE) ? HEXA_QUIVER_CARTRIDGE
                : chr.hasSkill(QUIVER_CARTRIDGE) ? QUIVER_CARTRIDGE : 0;
        if (skillId != 0) {
            tsm.putCharacterStatValue(QuiverCatridge, new Option(1, skillId, 0)); // hitStats sends it
        }
    }

    /**
     * The arrowhead swap animation: Skill.wz 3101009/mode/0 (Magic Arrows) and mode/1 (Blood Arrows), played by the
     * SkillMode user effect (checked in game on 272.3; HEXA Quiver Cartridge swaps show the same one).
     */
    static Effect quiverSwapEffect(int quiverMode) {
        return Effect.skillModeEffect(QUIVER_CARTRIDGE, quiverMode == QuiverMode.BLOOD_ARROWS ? 1 : 0, 0);
    }

    /**
     * The arrowheads a cast loads: the key swaps Magic Arrows for Blood Arrows (Enchanted Quiver or HEXA Quiver
     * Cartridge) and back; a login puts the kept ones back as they were, in one stat set and without the swap.
     */
    static int quiverMode(int current, boolean bloodArrows, int keptMode) {
        int wanted = keptMode > 0 ? keptMode
                : current == QuiverMode.MAGIC_ARROWS ? QuiverMode.BLOOD_ARROWS : QuiverMode.MAGIC_ARROWS;
        return wanted == QuiverMode.BLOOD_ARROWS && bloodArrows ? QuiverMode.BLOOD_ARROWS : QuiverMode.MAGIC_ARROWS;
    }

    /** QuiverCatridge nOption. */
    static final class QuiverMode {
        static final int MAGIC_ARROWS = 1;
        static final int BLOOD_ARROWS = 2;

        private QuiverMode() {
        }
    }

    // QuiverCatridge nOption: 1 Magic Arrows, 2 Blood Arrows; Quiver Barrage fires both
    private void quiverCartridge(TemporaryStatManager tsm, AttackInfo attackInfo) {
        if (!tsm.hasStat(QuiverCatridge) && !tsm.hasStat(QuiverBarrage)) {
            return;
        }
        if (attackInfo.skillId == ENCHANTED_QUIVER_ATOM || attackInfo.skillId == QUIVER_CARTRIDGE_ATOM
                || attackInfo.skillId == HEXA_QUIVER_CARTRIDGE_ATOM) {
            return;
        }
        int skillId = chr.hasSkill(HEXA_QUIVER_CARTRIDGE) ? HEXA_QUIVER_CARTRIDGE
                : chr.hasSkill(ENCHANTED_QUIVER) ? ENCHANTED_QUIVER : QUIVER_CARTRIDGE;
        int slv = Math.max(1, chr.getSkillLevel(skillId));
        SkillInfo si = SkillData.getSkillInfoById(skillId);
        boolean barrage = tsm.getOptByCTSAndSkill(QuiverBarrage, QUIVER_BARRAGE) != null;
        int mode = tsm.hasStat(QuiverCatridge) ? tsm.getOption(QuiverCatridge).nOption : 1;
        for (MobAttackInfo mai : attackInfo.mobAttackInfo) {
            Mob mob = (Mob) chr.getField().getLifeByObjectID(mai.mobId);
            if (mob == null) {
                continue;
            }
            if (barrage || mode == 2) {
                bloodArrowEffect(si, slv);
            }
            if (barrage || mode == 1) {
                magicArrowEffect(mob, si, slv);
            }
        }
    }

    void bloodArrowEffect(SkillInfo si, int slv) {
        if ((chr.hasSkill(HEXA_QUIVER_CARTRIDGE) || chr.hasSkill(ENCHANTED_QUIVER))
                && Util.succeedProp(si.getValue(w, slv))) {
            chr.heal((int) (chr.getMaxHP() * si.getValueD(t, slv) / 100D));
        }
    }

    private void magicArrowEffect(Mob mob, SkillInfo si, int slv) {
        if (Util.succeedProp(si.getValue(u, slv))) {
            ForceAtomEnum fae = ForceAtomEnum.BM_ARROW;
            ForceAtomInfo forceAtomInfo = new ForceAtomInfo(chr.getNewForceAtomKey(), fae.getInc(), 13, 12,
                    (int) Util.getAngleOfTwoPositions(chr.getPosition(), mob.getPosition()), 150, Util.getCurrentTime(), 1, 0,
                    new Position());
            chr.createForceAtom(new ForceAtom(chr.getId(), fae, mob.getObjectId(), chr.hasSkill(HEXA_QUIVER_CARTRIDGE) ? HEXA_QUIVER_CARTRIDGE_ATOM
                    : chr.hasSkill(ENCHANTED_QUIVER) ? ENCHANTED_QUIVER_ATOM : QUIVER_CARTRIDGE_ATOM, forceAtomInfo));
        }
    }

    public static final int HEXA_HURRICANE = 3141000;
    public static final int HEXA_HURRICANE_SHOOTOUT = 3141001;

    // HEXA Hurricane: each hit gives a special arrowhead (up to w2); Shootout Mode uses one per hit. The client lets
    // you switch at s2 and reads the count as SixthStormArrowEx's n.
    private void hurricaneArrowheads(TemporaryStatManager tsm, AttackInfo attackInfo) {
        int id = attackInfo.skillId;
        if (id != HEXA_HURRICANE && id != HEXA_HURRICANE_SHOOTOUT) {
            return;
        }
        int slv = chr.getSkillLevel(HEXA_HURRICANE);
        SkillInfo si = SkillData.getSkillInfoById(HEXA_HURRICANE);
        if (slv <= 0 || si == null) {
            return;
        }
        int count = tsm.hasStat(SixthStormArrowEx) ? tsm.getOption(SixthStormArrowEx).nOption : 0;
        int next = id == HEXA_HURRICANE ? Math.min(si.getValue(w2, slv), count + 1) : Math.max(0, count - 1);
        if (next == count) {
            return;
        }
        if (next <= 0) {
            tsm.removeStat(SixthStormArrowEx);
            tsm.sendResetStatPacket();
            return;
        }
        tsm.putCharacterStatValue(SixthStormArrowEx, new Option(next, HEXA_HURRICANE, 0));
        tsm.sendSetStatPacket();
    }

    public static final int EXTRA_QUIVER_CARTRIDGE = 3141009;
    public static final int EXTRA_QUIVER_MAGIC = 3140010; // the special arrowheads (SecondAtoms)
    public static final int EXTRA_QUIVER_BLOOD = 3140011;
    private int extraQuiverMagic, extraQuiverBlood; // special arrowheads loaded in each cartridge
    private long extraQuiverNext;

    /**
     * Extra Quiver Cartridge: each attack with the cartridge in use loads a special arrowhead into the other one (up
     * to w2 each). While the skill is on, direct hits fire them (y per cartridge, at most every u ms) as their
     * SecondAtoms; it ends when none are left.
     */
    private void extraQuiver(TemporaryStatManager tsm, AttackInfo attackInfo) {
        int id = attackInfo.skillId;
        if (!chr.hasSkill(EXTRA_QUIVER_CARTRIDGE) || id == EXTRA_QUIVER_MAGIC || id == EXTRA_QUIVER_BLOOD
                || id == ENCHANTED_QUIVER_ATOM || id == QUIVER_CARTRIDGE_ATOM || id == HEXA_QUIVER_CARTRIDGE_ATOM
                || id == SPEED_MIRAGE_ATOM || id == HEXA_SPEED_MIRAGE_ATOM || SkillConstants.isForceAtomSkill(id)) {
            return;
        }
        SkillInfo si = SkillData.getSkillInfoById(EXTRA_QUIVER_CARTRIDGE);
        int slv = chr.getSkillLevel(EXTRA_QUIVER_CARTRIDGE);
        if (tsm.getOptByCTSAndSkill(ExtraQuiverCatridge, EXTRA_QUIVER_CARTRIDGE) == null) {
            if (!tsm.hasStat(QuiverCatridge)) {
                return;
            }
            int max = si.getValue(w2, slv);
            boolean magicInUse = tsm.getOption(QuiverCatridge).nOption == 1;
            if (magicInUse && extraQuiverBlood < max) {
                extraQuiverBlood++;
            } else if (!magicInUse && extraQuiverMagic < max) {
                extraQuiverMagic++;
            } else {
                return;
            }
            showExtraQuiverLoads(tsm);
            return;
        }
        long now = Util.getCurrentTimeLong();
        Mob target = attackInfo.mobAttackInfo.stream().map(mai -> mai.mob).filter(Objects::nonNull)
                .filter(m -> m.getHp() > 0).findFirst().orElse(null);
        if (now < extraQuiverNext || target == null) {
            return;
        }
        SkillInfo magicSi = SkillData.getSkillInfoById(EXTRA_QUIVER_MAGIC);
        int per = Math.max(1, magicSi == null ? 1 : magicSi.getValue(y, slv));
        extraQuiverNext = now + Math.max(100, magicSi == null ? 240 : magicSi.getValue(u, slv));
        List<net.swordie.ms.client.character.skills.atom.secondatom.SecondAtom> atoms = new ArrayList<>();
        int magic = Math.min(per, extraQuiverMagic);
        int blood = Math.min(per, extraQuiverBlood);
        extraQuiverMagic -= magic;
        extraQuiverBlood -= blood;
        addExtraQuiverAtoms(atoms, EXTRA_QUIVER_MAGIC, magic, target);
        addExtraQuiverAtoms(atoms, EXTRA_QUIVER_BLOOD, blood, target);
        if (!atoms.isEmpty()) {
            chr.spawnSecondAtoms(atoms);
        }
        if (extraQuiverMagic + extraQuiverBlood <= 0) {
            tsm.removeStat(ExtraQuiverCatridge);
            tsm.sendResetStatPacket();
        }
        showExtraQuiverLoads(tsm);
    }

    private void addExtraQuiverAtoms(List<net.swordie.ms.client.character.skills.atom.secondatom.SecondAtom> atoms,
                                     int atomSkill, int count, Mob target) {
        SkillInfo atomSi = SkillData.getSkillInfoById(atomSkill);
        if (count <= 0 || atomSi == null || atomSi.getSecondAtomInfos().isEmpty()) {
            return;
        }
        for (int i = 0; i < count; i++) {
            var sai = atomSi.getSecondAtomInfos().get(Math.min(atoms.size(), atomSi.getSecondAtomInfos().size() - 1));
            atoms.add(new net.swordie.ms.client.character.skills.atom.secondatom.SecondAtom(chr.getNewSecondAtomKey(),
                    sai.getDataIndex(), atoms.size(), chr.getId(), target.getObjectId(), atomSkill, sai.getCreateDelay(),
                    sai.getEnableDelay(), sai.getRotate(), sai.getExpire(), 360, sai.getAttackableCount(),
                    chr.getPosition().deepCopy(), sai.getCustomList()));
        }
    }

    // the loaded counts: ExtraQuiverMagic / ExtraQuiverVamp n, gone at 0
    private void showExtraQuiverLoads(TemporaryStatManager tsm) {
        boolean reset = false;
        for (Object[] load : new Object[][]{{ExtraQuiverMagic, extraQuiverMagic, EXTRA_QUIVER_MAGIC},
                {ExtraQuiverVamp, extraQuiverBlood, EXTRA_QUIVER_BLOOD}}) {
            CharacterTemporaryStat cts = (CharacterTemporaryStat) load[0];
            int n = (int) load[1];
            if (n > 0) {
                tsm.putCharacterStatValue(cts, new Option(n, (int) load[2], 0));
            } else if (tsm.hasStat(cts)) {
                tsm.removeStat(cts);
                reset = true;
            }
        }
        tsm.sendSetStatPacket();
        if (reset) {
            tsm.sendResetStatPacket();
        }
    }

    // Attack related methods ------------------------------------------------------------------------------------------

    public static final int SPEED_MIRAGE = 3111015; // on/off
    public static final int SPEED_MIRAGE_ATOM = 3111016;
    public static final int SPEED_MIRAGE_II = 3120021;
    public static final int HEXA_SPEED_MIRAGE = 3141013;
    public static final int HEXA_SPEED_MIRAGE_ATOM = 3141014;
    private int speedMirageStrikes; // stacks shown on the buff icon
    private int speedMirageQuickHits; // hits of the rapid skills toward the next strike
    private long speedMirageNext;

    /**
     * Speed Mirage: after u arrow strikes (the rapid skills count every u2 hits as one) w afterimages fire seeking
     * arrows (the atom skill's SecondAtom) at a monster near the one hit; at most once a cooldown (1 s). The stacks
     * are pushed to the buff icon as it builds.
     */
    private void speedMirage(AttackInfo attackInfo) {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        int id = attackInfo.skillId;
        if (!tsm.hasStat(FlashMirage) || id == SPEED_MIRAGE_ATOM || id == HEXA_SPEED_MIRAGE_ATOM
                || NOT_DIRECT_ATTACKS.contains(id)) {
            return;
        }
        boolean hexa = chr.hasSkill(HEXA_SPEED_MIRAGE);
        int toggle = hexa ? HEXA_SPEED_MIRAGE : SPEED_MIRAGE;
        SkillInfo si = SkillData.getSkillInfoById(toggle);
        SkillInfo atomSi = SkillData.getSkillInfoById(hexa ? HEXA_SPEED_MIRAGE_ATOM : SPEED_MIRAGE_ATOM);
        if (si == null || atomSi == null || atomSi.getSecondAtomInfos().isEmpty()) {
            return;
        }
        int slv = Math.max(1, chr.getSkillLevel(toggle));
        int need = si.getValue(u, slv);
        int images = si.getValue(w, slv);
        int perStrike = Math.max(1, si.getValue(u2, slv));
        if (!hexa && chr.hasSkill(SPEED_MIRAGE_II)) {
            SkillInfo ii = SkillData.getSkillInfoById(SPEED_MIRAGE_II);
            int iiLv = chr.getSkillLevel(SPEED_MIRAGE_II);
            need = ii.getValue(u, iiLv) > 0 ? ii.getValue(u, iiLv) : need;
            images = ii.getValue(w, iiLv) > 0 ? ii.getValue(w, iiLv) : images;
            perStrike = ii.getValue(u2, iiLv) > 0 ? ii.getValue(u2, iiLv) : perStrike;
        }
        need = Math.max(1, need);
        boolean rapid = isSpeedMirageRapidSkill(id);
        if (speedMirageStrikes < need) {
            if (rapid && ++speedMirageQuickHits < perStrike) {
                return; // the rapid skills need u2 hits per strike
            }
            if (rapid) {
                speedMirageQuickHits = 0;
            }
            speedMirageStrikes++;
            if (speedMirageStrikes < need) {
                showSpeedMirageStacks(tsm, toggle, speedMirageStrikes + 1);
            }
        }
        if (speedMirageStrikes < need) {
            return;
        }
        long now = Util.getCurrentTimeLong();
        if (now < speedMirageNext) {
            return; // full, but the cooldown is still running
        }
        speedMirageStrikes = 0;
        speedMirageQuickHits = 0;
        speedMirageNext = now + Math.max(1, si.getValue(cooltime, slv)) * 1000L;
        showSpeedMirageStacks(tsm, toggle, 1);
        Mob hit = attackInfo.mobAttackInfo.stream().map(mai -> mai.mob).filter(Objects::nonNull)
                .filter(m -> m.getHp() > 0).findFirst().orElse(null);
        Rect range = si.getFirstRect();
        List<Mob> inRange = range == null || chr.getField() == null ? List.of()
                : chr.getField().getMobsInRect(chr.getRectAround(range));
        List<Mob> targets = speedMirageTargets(hit, inRange);
        if (targets.isEmpty()) {
            return;
        }
        List<net.swordie.ms.client.character.skills.atom.secondatom.SecondAtom> atoms = new ArrayList<>();
        List<int[]> afterimages = new ArrayList<>();
        int count = Math.max(1, images);
        for (int i = 0; i < count; i++) {
            Mob target = targets.get(i % targets.size());
            var sai = atomSi.getSecondAtomInfos().get(Math.min(i, atomSi.getSecondAtomInfos().size() - 1));
            // afterimages around the target, alternately left/right and above/below
            int dx = (i % 2 == 0 ? -1 : 1) * Util.getRandom(130, 250);
            int dy = (i / 2 % 2 == 0 ? -1 : 1) * Util.getRandom(60, 120);
            Position pos = new Position(target.getPosition().getX() + dx, target.getPosition().getY() + dy);
            afterimages.add(new int[]{pos.getX(), pos.getY(), dx < 0 ? 1 : 0, dy < 0 ? 325 : 45});
            atoms.add(new net.swordie.ms.client.character.skills.atom.secondatom.SecondAtom(chr.getNewSecondAtomKey(),
                    sai.getDataIndex(), i, chr.getId(), target.getObjectId(), atomSi.getSkillId(), sai.getCreateDelay(),
                    sai.getEnableDelay(), sai.getRotate(), sai.getExpire(), 360, sai.getAttackableCount(), pos,
                    sai.getCustomList()));
        }
        chr.spawnSecondAtoms(atoms);
        Effect eff = Effect.speedMirage(toggle, chr.getId(), afterimages);
        chr.write(UserPacket.effect(eff));
        chr.getField().broadcastPacket(UserRemote.effect(chr.getId(), eff), chr);
    }

    /**
     * Who the afterimages shoot at: the monster the attack hit first, then the other live monsters in the skill's
     * range (its first rect around the character, 1600 x 1000) in random order, so they also reach other platforms.
     * Afterimage i takes target i modulo the list.
     */
    static List<Mob> speedMirageTargets(Mob hit, List<Mob> inRange) {
        List<Mob> others = new ArrayList<>();
        for (Mob mob : inRange) {
            if (mob != null && mob.getHp() > 0 && mob != hit) {
                others.add(mob);
            }
        }
        Collections.shuffle(others);
        List<Mob> targets = new ArrayList<>();
        if (hit != null) {
            targets.add(hit);
        }
        targets.addAll(others);
        return targets;
    }

    /** The rapid arrow skills whose hits only count as one strike every u2 hits (the skill's tooltip). */
    private static boolean isSpeedMirageRapidSkill(int skillId) {
        switch (skillId) {
            case ARROW_PLATTER:
            case HEXA_ARROW_BLASTER:
            case HURRICANE:
            case HEXA_HURRICANE:
            case HEXA_HURRICANE_SHOOTOUT:
            case SILHOUETTE_MIRAGE:
            case SILHOUETTE_MIRAGE_ATTACK:
            case INHUMAN_SPEED:
            case INHUMAN_SPEED_2:
            case QUIVER_BARRAGE:
            case QUIVER_BARRAGE_ATOM:
            case STORM_OF_ARROWS:
            case STORM_OF_ARROWS_AA:
                return true;
            default:
                return false;
        }
    }

    /**
     * The skill's {@code number/icon1..99} is the stack count drawn on the buff icon (nOption); 0 has no number.
     */
    private void showSpeedMirageStacks(TemporaryStatManager tsm, int toggle, int stacks) {
        tsm.putCharacterStatValue(FlashMirage, new Option(stacks, toggle, 0));
        tsm.sendSetStatPacket();
    }

    private boolean isBowMasterSkillId(int skillId) {
        return JobConstants.isBowMaster(SkillConstants.getSkillRootFromSkill(skillId)) || Arrays.stream(handledAttacks).anyMatch(s -> s == skillId);
    }

    @Override
    public boolean sendsFinalAttackRequest() {
        return true;
    }

    @Override
    public void handleAttack(Client c, AttackInfo attackInfo) {
        Char chr = c.getChr();
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        Skill skill = chr.getSkill(attackInfo.skillId);
        int skillID = 0;
        SkillInfo si = null;
        boolean hasHitMobs = attackInfo.mobAttackInfo.size() > 0;
        int slv = 0;
        if (skill != null) {
            si = SkillData.getSkillInfoById(skill.getSkillId());
            slv = skill.getCurrentLevel();
            skillID = skill.getSkillId();
        }
        boolean finalAttackWent = attackInfo.summon == null && asksForFinalAttack(attackInfo.skillId) && sendFinalAttackRequest(attackInfo);
        if (hasHitMobs && isBowMasterSkillId(attackInfo.skillId)) {
            loadQuiverCartridge(tsm);
            hitStats(tsm, attackInfo, finalAttackWent);

            // Quiver Cartridge | Enchanted Cartridge
            quiverCartridge(tsm, attackInfo);

            // Storm of Arrows
            doStormOfArrowsAttack(attackInfo);

            // Quiver Barrage
            startQuiverBarrage(attackInfo);

            // Inhuman Speed
            incrementInhumanSpeedCounter(attackInfo);

            // Armor Break
            procArmorBreak();
            if (chr.hasSkillOnCooldown(ARMOR_BREAK)) {
                chr.reduceSkillCoolTime(ARMOR_BREAK, 1000);
            }

            // Speed Mirage
            speedMirage(attackInfo);

            // Extra Quiver Cartridge
            extraQuiver(tsm, attackInfo);

            // HEXA Hurricane special arrowheads
            hurricaneArrowheads(tsm, attackInfo);

            // Silhouette Mirage
            silhouetteMirageAttack(attackInfo);
        }

        Option o1 = new Option();
        Option o2 = new Option();
        Option o3 = new Option();
        Option o4 = new Option();
        switch (attackInfo.skillId) {
            case PHOENIX:
            case HEXA_PHOENIX:
                o1.nOption = 1;
                o1.rOption = skillID;
                o1.tOption = PHOENIX_STUN_SEC;

                DebuffUtil.applyDebuffOnMobs(chr, MobStat.Stun, o1, attackInfo.getMobIds(), new DebuffInfo(true, si.getValue(prop, slv)));
                break;
            case GRITTY_GUST:
            case HEXA_GRITTY_GUST:
                for (MobAttackInfo mai : attackInfo.mobAttackInfo) {
                    Mob mob = (Mob) chr.getField().getLifeByObjectID(mai.mobId);
                    if (mob == null) {
                        continue;
                    }

                    MobTemporaryStat mts = mob.getTemporaryStat();
                    mts.createAndAddBurnedInfo(chr, skill);
                }
                break;
        }
        super.handleAttack(c, attackInfo);
    }

    private void silhouetteMirageAttack(AttackInfo attackInfo) {
        var skill = chr.getSkill(SILHOUETTE_MIRAGE);
        if (skill == null || chr.hasSkillOnCooldown(SILHOUETTE_MIRAGE_ATTACK)) {
            return;
        }

        var tsm = chr.getTemporaryStatManager();
        if (attackInfo.mobCount <= 0 || attackInfo.skillId == SILHOUETTE_MIRAGE_ATTACK || SkillConstants.isForceAtomSkill(attackInfo.skillId) || tsm.getOption(SilhouetteMirage).xOption <= 0) {
            return;
        }

        var si = SkillData.getSkillInfoById(skill.getSkillId());
        var siAttack = SkillData.getSkillInfoById(SILHOUETTE_MIRAGE_ATTACK);
        var slv = skill.getCurrentLevel();

        var bulletCount = si.getValue(SkillStat.bulletCount, slv);

        // Effect
        var effect = Effect.showSillhouteMirageAttack(SILHOUETTE_MIRAGE, 0, attackInfo.chrPos);
        chr.write(UserPacket.effect(effect));

        // Force Atom
        var fae = ForceAtomEnum.SILHOUTTE_MIRAGE;
        List<ForceAtomInfo> faiList = new ArrayList<>();
        List<Integer> targetList = new ArrayList<>();
        var delay = siAttack.getValue(q2, slv); // init 90  += 210 every atom
        var ballDelay = siAttack.getValue(SkillStat.ballDelay, slv);
        for (int i = 0; i < bulletCount; i++) {
            var fImpact = Util.getRandom(21, 27);
            var sImpact = Util.getRandom(7, 12);
            var fai = new ForceAtomInfo(1, fae.getInc(), fImpact, sImpact,
                    0, delay += ballDelay, Util.getCurrentTime(), 0, 0,
                    new Position(42, -150));
            var target = Util.getRandomFromCollection(attackInfo.mobAttackInfo).mobId;

            faiList.add(fai);
            targetList.add(target);
        }
        var fa = new ForceAtom(false, chr.getId(), chr.getId(), fae,
                true, targetList, SILHOUETTE_MIRAGE_ATTACK, faiList, new Rect(), 0, 0,
                new Position(), 0, new Position(), 0);
        chr.createForceAtom(fa);

        chr.addSkillCoolTime(SILHOUETTE_MIRAGE_ATTACK, si.getValue(w, slv));
    }

    private void incrementInhumanSpeedCounter(AttackInfo attackInfo) {
        if (attackInfo.skillId == INHUMAN_SPEED || SkillConstants.isForceAtomSkill(attackInfo.skillId)) {
            return;
        }
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        if (!chr.hasSkill(INHUMAN_SPEED)
                || tsm.getOptByCTSAndSkill(ExtraSkillCTS, INHUMAN_SPEED) != null
                || tsm.getOptByCTSAndSkill(ExtraSkillCTS, INHUMAN_SPEED_2) != null) {
            return;
        }
        SkillInfo si = SkillData.getSkillInfoById(INHUMAN_SPEED);
        if (si == null) {
            return;
        }
        int slv = Math.max(1, chr.getSkillLevel(INHUMAN_SPEED));
        if (++inhumanSpeedCounter < Math.max(1, si.getValue(u, slv))) {
            return;
        }
        inhumanSpeedCounter = 0;
        giveInhumanPassiveBuff(si, slv);
    }

    /** The passive afterimage lasts q seconds; the client makes it attack (and asks for its arrows) once it has the stat. */
    private void giveInhumanPassiveBuff(SkillInfo si, int slv) {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        int duration = Math.max(1, si.getValue(q, slv));
        tsm.putCharacterStatValue(ExtraSkillCTS, new Option(1, INHUMAN_SPEED_2, duration));
        tsm.putCharacterStatValue(TempSecondaryStat, new Option(1, INHUMAN_SPEED_2, duration));
        tsm.sendSetStatPacket();
        chr.write(UserPacket.effect(inhumanSpeedPassiveEffect(chr.getLevel(), chr.getSkillLevel(INHUMAN_SPEED_2))));
    }

    public static Effect inhumanSpeedPassiveEffect(int chrLevel, int passiveLevel) {
        return Effect.skillUse(INHUMAN_SPEED_2, chrLevel, Math.max(1, passiveLevel), 0);
    }

    /** An attack the player aims with a skill: not a final attack, a cartridge arrow, a Storm of Arrows zone hit, a Barrage arrow or Inhuman Speed's afterimage. */
    public static boolean isDirectSkillAttack(int skillId) {
        return skillId != INHUMAN_SPEED_2 && !SkillConstants.isForceAtomSkill(skillId) && !NOT_DIRECT_ATTACKS.contains(skillId);
    }

    /** Whether the attack asks for a final attack (GMS sends the request for these and Inhuman Speed's afterimage only). */
    public static boolean asksForFinalAttack(int skillId) {
        return skillId == INHUMAN_SPEED || skillId == INHUMAN_SPEED_2 || isDirectSkillAttack(skillId);
    }

    /** Whether a cartridge hit re-sends the Quiver Cartridge stat: direct attacks, Storm of Arrows zones and Barrage arrows. */
    public static boolean refreshesQuiverStat(int skillId) {
        return isDirectSkillAttack(skillId) || skillId == STORM_OF_ARROWS_AA || skillId == QUIVER_BARRAGE_ATOM;
    }

    /** The cartridge effect shows when a final attack goes off, and on every hit of a cartridge arrow, Storm of Arrows zone or Barrage arrow. */
    public static boolean showsCartridgeEffect(int skillId, boolean finalAttackWent) {
        return finalAttackWent || skillId == STORM_OF_ARROWS_AA || skillId == QUIVER_BARRAGE_ATOM
                || skillId == QUIVER_CARTRIDGE_ATOM || skillId == ENCHANTED_QUIVER_ATOM || skillId == HEXA_QUIVER_CARTRIDGE_ATOM;
    }

    public static boolean focusedFuryReady(long now, long last, int intervalMs) {
        return now - last >= intervalMs;
    }

    public static int nextFocusedFury(int current) {
        return Math.min(FOCUSED_FURY_MAX, current + 1);
    }

    private boolean sendFinalAttackRequest(AttackInfo attackInfo) {
        int finalAttack = getFinalAttackSkill();
        List<Integer> mobsHit = attackInfo.mobAttackInfo.stream().map(mai -> mai.mobId).collect(Collectors.toList());
        chr.write(FieldPacket.finalAttackRequest(chr, attackInfo.skillId, finalAttack, mobsHit));
        return finalAttack > 0;
    }

    /** One packet for the Quiver Cartridge, Focused Fury and Mortal Blow stats of a hit, then the cartridge and Focused Fury effects. */
    private void hitStats(TemporaryStatManager tsm, AttackInfo attackInfo, boolean finalAttackWent) {
        int id = attackInfo.skillId;
        if (attackInfo.summon == null && isDirectSkillAttack(id)) {
            stepMortalBlow(tsm);
        }
        boolean loaded = tsm.hasStat(QuiverCatridge);
        if (loaded && refreshesQuiverStat(id)) {
            Option quiver = tsm.getOption(QuiverCatridge);
            tsm.putCharacterStatValue(QuiverCatridge, new Option(quiver.nOption, quiver.rOption, 0));
        }
        boolean fury = stepFocusedFury(tsm);
        tsm.sendSetStatPacket();
        if (loaded && showsCartridgeEffect(id, finalAttackWent)) {
            Effect cartridge = Effect.skillSpecial(QUIVER_CARTRIDGE);
            cartridge.setArg2(attackInfo.slv > 0 ? attackInfo.slv : chr.getSkillLevel(id));
            chr.write(UserPacket.effect(cartridge));
            chr.getField().broadcastPacket(UserRemote.effect(chr.getId(), cartridge), chr);
        }
        if (fury) {
            Skill skill = chr.getSkill(FOCUSED_FURY);
            Effect effect = Effect.skillUse(FOCUSED_FURY, chr.getLevel(), skill.getCurrentLevel(), 0);
            chr.write(UserPacket.effect(effect));
            chr.getField().broadcastPacket(UserRemote.effect(chr.getId(), effect), chr);
        }
    }

    private boolean stepFocusedFury(TemporaryStatManager tsm) {
        if (!chr.hasSkill(FOCUSED_FURY)) {
            return false;
        }
        SkillInfo si = SkillData.getSkillInfoById(FOCUSED_FURY);
        int slv = chr.getSkillLevel(FOCUSED_FURY);
        long now = System.currentTimeMillis();
        if (!focusedFuryReady(now, lastFocusedFury, si.getValue(y, slv))) {
            return false;
        }
        lastFocusedFury = now;
        int count = tsm.hasStat(BowMasterConcentration) ? tsm.getOption(BowMasterConcentration).nOption : 0;
        tsm.putCharacterStatValue(BowMasterConcentration, new Option(nextFocusedFury(count), FOCUSED_FURY, si.getValue(time, slv)));
        return true;
    }

    private void stepMortalBlow(TemporaryStatManager tsm) {
        if (!chr.hasSkill(MORTAL_BLOW_BOW) || tsm.getOptByCTSAndSkill(IndieDamR, MORTAL_BLOW_BOW) != null) {
            return;
        }
        SkillInfo si = SkillData.getSkillInfoById(MORTAL_BLOW_BOW);
        int slv = chr.getSkillLevel(MORTAL_BLOW_BOW);
        int hits = tsm.hasStat(BowMasterMortalBlow) ? tsm.getOption(BowMasterMortalBlow).nOption : 0;
        if (hits < si.getValue(x, slv)) {
            tsm.putCharacterStatValue(BowMasterMortalBlow, new Option(hits + 1, MORTAL_BLOW_BOW, 0));
            return;
        }
        tsm.removeStatsBySkill(MORTAL_BLOW_BOW);
        int duration = si.getValue(time, slv);
        tsm.putCharacterStatValue(IndieDamR, new Option(si.getValue(y, slv), MORTAL_BLOW_BOW, duration));
        tsm.putCharacterStatValue(IndieFloating, new Option(1, MORTAL_BLOW_BOW, duration));
    }

    /**
     * A hit during Quiver Barrage starts a volley of y flaming arrows spread over the monsters hit, at most u2
     * volleys a cast; the arrow skill's cooldown (z seconds) spaces the volleys.
     */
    private void startQuiverBarrage(AttackInfo attackInfo) {
        var tsm = chr.getTemporaryStatManager();
        if (chr.hasSkillOnCooldown(QUIVER_BARRAGE_ATOM) || attackInfo.skillId == STORM_OF_ARROWS_AA
                || attackInfo.skillId == QUIVER_BARRAGE_ATOM || tsm.getOptByCTSAndSkill(QuiverBarrage, QUIVER_BARRAGE) == null) {
            return;
        }
        int slv = chr.getSkillLevel(QUIVER_BARRAGE);
        var si = SkillData.getSkillInfoById(QUIVER_BARRAGE);
        int maxVolleys = Math.max(1, si.getValue(u2, slv));
        if (quiverBarrageVolleys >= maxVolleys) {
            return;
        }
        int arrows = Math.max(1, si.getValue(y, slv));
        // GMS starts the client's own volley with Out 1455 (two mob ids and y), which has no writer here yet, so the
        // server fires the y arrows at the spacing of the client's arrow requests
        List<Mob> targets = new ArrayList<>();
        for (MobAttackInfo mai : attackInfo.mobAttackInfo) {
            if (mai.mob != null) {
                targets.add(mai.mob);
            }
        }
        if (targets.isEmpty()) {
            return;
        }
        for (int i = 0; i < arrows; i++) {
            Mob mob = targets.get(i % targets.size());
            int mobId = mob.getObjectId();
            Position target = mob.getPosition().deepCopy();
            long delay = (long) i * BARRAGE_ARROW_SPACING_MS;
            if (delay == 0) {
                createBarrageAtom(mobId, target);
            } else {
                EventManager.addEvent(() -> {
                    if (chr.getField() != null
                            && chr.getTemporaryStatManager().getOptByCTSAndSkill(QuiverBarrage, QUIVER_BARRAGE) != null) {
                        createBarrageAtom(mobId, target);
                    }
                }, delay, TimeUnit.MILLISECONDS);
            }
        }
        chr.addSkillCoolTime(QUIVER_BARRAGE_ATOM, si.getValue(z, slv) * 1000);
        quiverBarrageVolleys++;
    }

    /** One flaming arrow at the enemy and spot the client names. */
    private void createBarrageAtom(int mobId, Position target) {
        ForceAtomEnum fae = ForceAtomEnum.QUIVER_FULL_BURST;
        ForceAtomInfo fai = new ForceAtomInfo(chr.getNewForceAtomKey(), fae.getInc(), BARRAGE_FIRST_IMPACT,
                Util.getRandom(BARRAGE_SECOND_IMPACT_MIN, BARRAGE_SECOND_IMPACT_MAX + 1),
                Util.getRandom(BARRAGE_ANGLE_MIN, BARRAGE_ANGLE_MAX + 1),
                Util.getRandom(BARRAGE_DELAY_MIN, BARRAGE_DELAY_MAX + 1), Util.getCurrentTime(), 0, 0, new Position(0, 0));
        ForceAtom fa = new ForceAtom(chr.getId(), fae, 0, QUIVER_BARRAGE_ATOM, fai);
        fa.setToMob(false);
        fa.setForcedTargetPosition(target);
        fa.setForcedTargetMobId(mobId);
        chr.createForceAtom(fa);
    }

    /** One Quiver Barrage arrow at the enemy and spot the client names. */
    private void barrageArrow(InPacket inPacket) {
        if (chr.getTemporaryStatManager().getOptByCTSAndSkill(QuiverBarrage, QUIVER_BARRAGE) == null
                || inPacket.getUnreadAmount() < BARRAGE_ARROW_REQUEST_BYTES) {
            return;
        }
        inPacket.decodeByte();
        inPacket.decodeInt();
        inPacket.decodeInt();
        inPacket.decodeInt();
        Position target = new Position(inPacket.decodeInt(), inPacket.decodeInt());
        int mobId = inPacket.decodeInt();
        createBarrageAtom(mobId, target);
    }

    private void procArmorBreak() {
        if (!chr.hasSkill(ARMOR_BREAK) || chr.hasSkillOnCooldown(ARMOR_BREAK)) {
            return;
        }
        Skill skill = chr.getSkill(ARMOR_BREAK);
        SkillInfo si = SkillData.getSkillInfoById(skill.getSkillId());
        int slv = skill.getCurrentLevel();
        if (si.getValue(y, slv) <= 0) {
            return; // v265: a plain passive (Ignore Defense), no proc with a cooldown
        }

        chr.write(UserPacket.effect(Effect.skillUse(skill.getSkillId(), chr.getLevel(), slv, 0)));
        chr.getField().broadcastPacket(UserRemote.effect(chr.getId(), Effect.skillUse(skill.getSkillId(), chr.getLevel(), slv, 0)));
        chr.addSkillCoolTime(skill.getSkillId(), si.getValue(y, slv) * 1000);
    }

    private void doStormOfArrowsAttack(AttackInfo attackInfo) {
        if (attackInfo.skillId == STORM_OF_ARROWS_AA || SkillConstants.isForceAtomSkill(attackInfo.skillId) || chr.hasSkillOnCooldown(-STORM_OF_ARROWS_AA)) {
            return;
        }

        TemporaryStatManager tsm = chr.getTemporaryStatManager();

        if (tsm.getOptByCTSAndSkill(IndieDamR, STORM_OF_ARROWS) != null) {
            Field field = chr.getField();
            for (int i = 0; i < 5; i++) {
                Mob mob = Util.getRandomFromCollection(chr.getField().getMobs());
                AffectedArea aa = AffectedArea.getPassiveAA(chr, STORM_OF_ARROWS_AA, (byte) chr.getSkill(STORM_OF_ARROWS).getCurrentLevel());
                if (mob == null) {
                    continue;
                }
                aa.setPosition(new Position(mob.getX() + 250, mob.getY()));
                aa.setDuration(SkillData.getSkillInfoById(STORM_OF_ARROWS_AA).getValue(time, chr.getSkillLevel(STORM_OF_ARROWS)));
                int randomX = new Random().nextInt(200) - 100;
                int randomY = new Random().nextInt(150) - 75;
                aa.setPosition(new Position(aa.getX() + randomX, aa.getY() + randomY));
                aa.setRect(aa.getPosition().getRectAround(SkillData.getSkillInfoById(STORM_OF_ARROWS_AA).getLastRect()));
                field.spawnAffectedArea(aa);
            }
            chr.addSkillCoolTime(-STORM_OF_ARROWS_AA, chr.getSkillStatValue(x, STORM_OF_ARROWS) * 1000);
        }
    }

    private Skill getFinalAtkSkill() {
        Skill skill = null;
        if (chr.hasSkill(FINAL_ATTACK_BOW)) {
            skill = chr.getSkill(FINAL_ATTACK_BOW);
        }
        if (chr.hasSkill(ADVANCED_FINAL_ATTACK_BOW)) {
            skill = chr.getSkill(ADVANCED_FINAL_ATTACK_BOW);
        }
        return skill;
    }

    @Override
    public int getFinalAttackSkill() {
        int fa = rollFinalAttack(getFinalAtkSkill(), 0);
        return fa != 0 ? fa : super.getFinalAttackSkill();
    }

    @Override
    public void handleKeyDownSkill(Char chr, int skillID, InPacket inPacket) {
        var tsm = chr.getTemporaryStatManager();

        if (skillID == COVERING_FIRE) {
            Option held = new Option(1, COVERING_FIRE, 0);
            held.xOption = 1;
            tsm.putCharacterStatValue(KeyDownMoving, held);
            tsm.sendSetStatPacket();
        }

        super.handleKeyDownSkill(chr, skillID, inPacket);
    }

    @Override
    public void handleCancelKeyDownSkill(Char chr, int skillID) {
        var tsm = chr.getTemporaryStatManager();

        if (skillID == COVERING_FIRE && tsm.hasStatBySkillId(COVERING_FIRE)) {
            tsm.removeStatsBySkill(COVERING_FIRE);
            tsm.sendResetStatPacket();
        }

        super.handleCancelKeyDownSkill(chr, skillID);
    }

    // Skill related methods -------------------------------------------------------------------------------------------

    @Override
    public void handleSkill(Char chr, TemporaryStatManager tsm, int skillId, int slv, InPacket inPacket, SkillUseInfo skillUseInfo) {
        super.handleSkill(chr, tsm, skillId, slv, inPacket, skillUseInfo);
        Skill skill = chr.getSkill(skillId);
        SkillInfo si = null;
        if (skill != null) {
            si = SkillData.getSkillInfoById(skillId);
        }
        Option o1 = new Option();
        Option o2 = new Option();
        Option o3 = new Option();
        switch (skillId) {
            case ZEPHYR_SHIELD:
                // invincible for time sec (GMS: IndieNotDamaged)
                if (si != null) {
                    tsm.putCharacterStatValue(IndieNotDamaged, new Option(1, skillId, si.getValue(time, slv)), true);
                }
                break;
            case SPEED_MIRAGE:
            case HEXA_SPEED_MIRAGE:
                // on/off; the stacks on the icon and the afterimages come from speedMirage()
                if (tsm.hasStat(FlashMirage)) {
                    tsm.removeStat(FlashMirage);
                    tsm.sendResetStatPacket();
                } else {
                    tsm.putCharacterStatValue(FlashMirage, new Option(1, skillId, 0));
                }
                speedMirageStrikes = 0;
                speedMirageQuickHits = 0;
                break;
            case EXTRA_QUIVER_CARTRIDGE:
                o1.nOption = 1;
                o1.rOption = skillId;
                o1.tOption = si.getValue(time, slv);
                tsm.putCharacterStatValue(ExtraQuiverCatridge, o1);
                extraQuiverNext = 0;
                break;
            case QUIVER_CARTRIDGE:
            case HEXA_QUIVER_CARTRIDGE:
                o1.nOption = quiverMode(tsm.hasStat(QuiverCatridge) ? tsm.getOption(QuiverCatridge).nOption : 0,
                        skillId == HEXA_QUIVER_CARTRIDGE || chr.hasSkill(ENCHANTED_QUIVER), skillUseInfo.keptMode);
                o1.rOption = skillId;
                tsm.putCharacterStatValue(QuiverCatridge, o1);
                if (skillUseInfo.keptMode == 0) {
                    chr.write(UserPacket.effect(quiverSwapEffect(o1.nOption)));
                }
                break;
            case CONCENTRATION:
                o1.nOption = si.getValue(indiePad, slv);
                o1.rOption = skillId;
                o1.tOption = si.getValue(time, slv);
                tsm.putCharacterStatValue(IndiePAD, o1);
                o3.nOption = si.getValue(y, slv); // v271: no stance x in the data
                o3.rOption = skillId;
                o3.tOption = si.getValue(time, slv);
                tsm.putCharacterStatValue(Preparation, o3); //preparation = BD%
                break;
            case STORM_OF_ARROWS:
                o1.nOption = si.getValue(indieDamR, slv);
                o1.rOption = skillId;
                o1.tOption = si.getValue(time, slv);
                tsm.putCharacterStatValue(IndieDamR, o1);
                break;
            case INHUMAN_SPEED:
                o1.nOption = 1;
                o1.rOption = skillId;
                o1.tOption = si.getValue(time, slv);
                tsm.putCharacterStatValue(ExtraSkillCTS, o1);
                tsm.putCharacterStatValue(TempSecondaryStat, new Option(1, skillId, si.getValue(time, slv)));
                chr.write(UserPacket.inhumanSpeedAfterimage(chr.getId(), true,
                        tsm.stretchedMillis(skillId, si.getValue(time, slv))));
                break;
            case QUIVER_BARRAGE_ATOM:
                barrageArrow(inPacket);
                break;
            case QUIVER_BARRAGE:
                tsm.removeStatsBySkill(ENCHANTED_QUIVER);
                quiverBarrageVolleys = 0;
                o1.nOption = 1;
                o1.rOption = skillId;
                o1.tOption = si.getValue(time, slv);
                tsm.putCharacterStatValue(QuiverBarrage, o1);
                o2.nOption = si.getValue(indiePadR, slv);
                o2.rOption = skillId;
                o2.tOption = si.getValue(time, slv);
                tsm.putCharacterStatValue(IndiePADR, o2);
                o3.nOption = si.getValue(indiePMdR, slv);
                o3.rOption = skillId;
                o3.tOption = si.getValue(time, slv);
                tsm.putCharacterStatValue(IndiePMdR, o3);
                break;
            case SILHOUETTE_MIRAGE:
                o1.nOption = 1;
                o1.rOption = skillId;
                o1.xOption = 0; // clones
                tsm.putCharacterStatValue(SilhouetteMirage, o1);
                EventManager.stopTimer(silhouetteMirageTimer);
                var delay = si.getValue(u, slv);
                if (delay > 0) {
                    silhouetteMirageTimer = EventManager.addFixedRateEvent(this::increaseSilhouetteMirageClone, delay, delay, TimeUnit.SECONDS);
                }
                break;
            case VICIOUS_SHOT:
                // Critical Damage += x% of the character's Critical Rate (the client applies it as a crit damage buff)
                o1.nOption = (int) (chr.getTotalStat(BaseStat.cr) * si.getValue(x, slv) / 100);
                o1.rOption = skillId;
                o1.tOption = si.getValue(time, slv);
                tsm.putCharacterStatValue(IndieCrDmg, o1);
                break;
        }
        tsm.sendSetStatPacket();
    }

    private void increaseSilhouetteMirageClone() {
        var tsm = chr.getTemporaryStatManager();
        if (!tsm.hasStat(SilhouetteMirage)) {
            return;
        }

        setSilhouetteMirageClones(tsm.getOption(SilhouetteMirage).xOption + 1);
    }

    private void setSilhouetteMirageClones(int clones) {
        var tsm = chr.getTemporaryStatManager();
        var opt = tsm.getOption(SilhouetteMirage);
        opt.xOption = Math.max(0, Math.min(clones, silhouetteMirageMaxClones()));
        tsm.updateBuffExtendTime(SilhouetteMirage, opt);
    }

    private int silhouetteMirageMaxClones() {
        return chr.getSkillStatValue(x, SILHOUETTE_MIRAGE);
    }

    @Override
    public void fillStacksOnWaitingRoomEntry() {
        super.fillStacksOnWaitingRoomEntry();
        if (chr.getTemporaryStatManager().hasStat(SilhouetteMirage)) {
            setSilhouetteMirageClones(silhouetteMirageMaxClones());
        }
    }

    private void decreaseSilhouetteMirageClone() {
        var tsm = chr.getTemporaryStatManager();
        if (!tsm.hasStat(SilhouetteMirage)) {
            return;
        }

        setSilhouetteMirageClones(tsm.getOption(SilhouetteMirage).xOption - 1);
    }


    // Hit related methods ---------------------------------------------------------------------------------------------


    @Override
    public void handleHit(Client c, InPacket inPacket, HitInfo hitInfo) {
        var tsm = chr.getTemporaryStatManager();
        if (tsm.hasStat(SilhouetteMirage) && tsm.getOption(SilhouetteMirage).xOption > 0) { // has Atleast 1 clone
            var si = SkillData.getSkillInfoById(SILHOUETTE_MIRAGE);
            var slv = chr.getSkillLevel(SILHOUETTE_MIRAGE);
            var threshold = chr.getHPPerc(si.getValue(y, slv));
            var protection = si.getValue(q, slv);
            if (hitInfo.clientHpDamage >= 0) {
                // The client cuts the hit itself (at the threshold or when it would kill) and sends the cut number:
                // a clone was used when that number is at least the cut threshold
                var triggerAt = Math.min(threshold, (long) chr.getHP() + 1);
                if (hitInfo.clientHpDamage > 0
                        && hitInfo.clientHpDamage >= (long) (triggerAt * (100 - protection) / 100D)) {
                    decreaseSilhouetteMirageClone();
                }
            } else if (hitInfo.hpDamage >= threshold) {
                decreaseSilhouetteMirageClone();
                hitInfo.hpDamage -= (hitInfo.hpDamage * protection) / 100D;
            }
        }
        super.handleHit(c, inPacket, hitInfo);
    }

    public void handleMobDebuffSkill(Char chr) {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        if (chr.hasSkill(FOCUSED_FURY) && tsm.hasStat(BowMasterConcentration)) {
            tsm.removeStatsBySkill(FOCUSED_FURY);
            tsm.sendResetStatPacket();
            chr.write(UserPacket.effect(Effect.skillSpecial(FOCUSED_FURY)));
            chr.getField().broadcastPacket(UserRemote.effect(chr.getId(), Effect.skillSpecial(FOCUSED_FURY)));
        }
    }

    @Override
    public void handleRemoveCTS(CharacterTemporaryStat cts, Option option) {
        if (cts.equals(SilhouetteMirage)) {
            EventManager.stopTimer(silhouetteMirageTimer);
        }
        super.handleRemoveCTS(cts, option);
    }

    @Override
    public void stopTimers() {
        EventManager.stopTimer(silhouetteMirageTimer);
        super.stopTimers();
    }


}
