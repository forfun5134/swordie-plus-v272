package net.swordie.ms.client.jobs.common;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.info.HitInfo;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.atom.secondatom.SecondAtom;
import net.swordie.ms.client.character.skills.debuff.DebuffUtil;
import net.swordie.ms.client.character.skills.info.AttackInfo;
import net.swordie.ms.client.character.skills.info.SecondAtomInfo;
import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.client.character.skills.info.SkillUseInfo;
import net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.client.jobs.Job;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.packet.Effect;
import net.swordie.ms.connection.packet.UserPool;
import net.swordie.ms.connection.packet.UserRemote;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.ms.constants.QuestConstants;
import net.swordie.ms.enums.AssistType;
import net.swordie.ms.enums.MoveAbility;
import net.swordie.ms.life.Summon;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.life.mob.MobStat;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.util.Position;
import net.swordie.ms.util.Rect;
import net.swordie.ms.util.Util;
import net.swordie.ms.world.field.Field;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static net.swordie.ms.client.character.skills.SkillStat.*;

/**
 * HEXA common skills: Sol Janus (the common node every 6th job has) and Phantom's Fate Shuffle switch.
 * <p>
 * Sol Janus is set to Dusk or Dawn from its skill window (HEXA_SOL_JANUS_REQUEST). Dusk: attacks now and then send
 * a volley of crystals around the player, for a little HP. Dawn: when hit, the client casts a ring that stays and
 * attacks; as many as the level's w2 (1, 2 from level 10, 3 from level 20), the oldest goes when another comes.
 */
public class HexaSkillHandler implements ICommonSkillHandler {

    public static final int SOL_JANUS = 500001000;
    public static final int SOL_JANUS_DUSK = 500001001;
    public static final int SOL_JANUS_DAWN = 500001002;
    public static final int SOL_JANUS_DAWN_2 = 500001003;
    public static final int SOL_JANUS_DAWN_3 = 500001004;
    public static final int SOL_HECATE = 500001005;
    public static final int SOL_HECATE_STYX = 500001006;
    public static final int SOL_ERDA_PARTICLE = 500001010;
    public static final int SOL_HECATE_CHARON = 500000007;
    public static final int SOL_HECATE_STYX_SEED = 500001011;
    public static final int SOL_HECATE_STYX_BIND = 500001014;
    public static final int SOL_HECATE_PACTUM = 500001009;

    public static final int COOLDOWN_ACCELERATION = 80004146;
    public static final int UNDYING_DETERMINATION = 80003874;
    public static final int UNDYING_DETERMINATION_2 = 80004116;
    public static final int LEGACY_OF_FIRST_TRANSCENDENCE = 80004118;
    /** Skill.wz 80004146 skillList: the skills Cooldown Acceleration shortens. */
    private static final Set<Integer> COOLDOWN_ACCELERATED = Set.of(Job.AEONIAN_RISE, UNDYING_DETERMINATION,
            UNDYING_DETERMINATION_2, LEGACY_OF_FIRST_TRANSCENDENCE);

    public static final int PHANTOM_FATE_SHUFFLE = 24141003;
    public static final int PHANTOM_HEXA_MILLE_AIGUILLES = 24141001;
    public static final int PHANTOM_HEXA_MILLE_AIGUILLES_FORTUNE = 24141002;

    // the client keeps the chosen mode in these quest records, under the skill's id
    private static final int HECATE_STYX_MS = 3000; // hardcode-ok: data dummyStr6=3 (Death Seed growth) matches, string stat
    private static final String SOL_JANUS_KEY = String.valueOf(SOL_JANUS);
    private static final String FATE_SHUFFLE_KEY = String.valueOf(PHANTOM_FATE_SHUFFLE);

    private static final int MS_PER_SECOND = 1000;
    private static final int HECATE_LAST_HIT_VARIANT = 2; // hardcode-ok: GMS, 5412 bursts end with 0, 1 or 2, each a third
    private static final int DUSK_RANGE = 500;
    private static final int DUSK_EFFECT_LEVEL = 1;
    private static final int AFTERIMAGE = 400001065;
    private static final int HEXA_AFTERIMAGE = 500001106;

    private final Char chr;

    public HexaSkillHandler(Char chr) {
        this.chr = chr;
    }

    private static boolean isDawn(int skillId) {
        return skillId == SOL_JANUS_DAWN || skillId == SOL_JANUS_DAWN_2 || skillId == SOL_JANUS_DAWN_3;
    }

    // ------------------------------------------------------------------------------------------------- requests

    /** One key of a quest-ex record; the record's other keys stay, also on a record loaded from the database. */
    private static void setRecord(Char chr, int questId, String key, int value) {
        Quest q = chr.getQuestManager().putExKeys(questId, Map.of(key, value));
        chr.write(WvsContext.message(MessagePacket.questRecordExMessage(q)));
    }

    /** Sol Janus set to Dusk (500001001) or Dawn (500001002); Dusk sends the dawn spirits away */
    public static void handleSolJanusRequest(Char chr, InPacket inPacket) {
        int skillId = inPacket.decodeInt();
        if (!chr.hasSkill(SOL_JANUS) || (skillId != SOL_JANUS_DUSK && skillId != SOL_JANUS_DAWN)) {
            chr.dispose();
            return;
        }
        if (skillId == SOL_JANUS_DUSK && chr.getField() != null) {
            Field field = chr.getField();
            for (Summon s : new ArrayList<>(field.getSummons())) {
                if (s.getChr() == chr && isDawn(s.getSkillID())) {
                    field.removeSummon(s);
                }
            }
        }
        setRecord(chr, QuestConstants.SKILL_COMMAND_LOCK_QUEST_ID, SOL_JANUS_KEY, skillId);
        chr.dispose();
    }

    /**
     * Sol Hecate: Pactum window: int value, int slot. The client reads the settings back from the skill command
     * record (21770) under "500001009_<slot>" (272 0x145f8e840); GMS answers with that record and nothing else.
     */
    public static void handleSolHecatePactumRequest(Char chr, InPacket inPacket) {
        int value = inPacket.decodeInt();
        int slot = inPacket.decodeInt();
        if (!chr.hasSkill(SOL_HECATE) || slot < 0 || slot > 2
                || (slot > 0 && value != 0 && !chr.hasSkill(value))) {
            chr.dispose();
            return;
        }
        setRecord(chr, QuestConstants.SKILL_COMMAND_LOCK_QUEST_ID, SOL_HECATE_PACTUM + "_" + slot, value);
    }

    private static boolean isDuskMode(Char chr) {
        Quest q = chr.getQuestManager().getQuestById(QuestConstants.SKILL_COMMAND_LOCK_QUEST_ID);
        return q != null && q.hasProperty(SOL_JANUS_KEY) && q.getIntProperty(SOL_JANUS_KEY) == SOL_JANUS_DUSK;
    }

    /** Phantom's HEXA Mille Aiguilles card switch: kept for the client, its two skills show the change */
    public static void handleFateShuffleRequest(Char chr, InPacket inPacket) {
        int skillId = inPacket.decodeInt();
        if (!chr.hasSkill(PHANTOM_FATE_SHUFFLE) && !chr.hasSkill(PHANTOM_HEXA_MILLE_AIGUILLES)) {
            chr.dispose();
            return;
        }
        setRecord(chr, QuestConstants.SKILL_COMMAND_LOCK_QUEST_ID_2, FATE_SHUFFLE_KEY, skillId);
        chr.write(UserPool.skillOnOffEffectOf(chr.getId(), PHANTOM_HEXA_MILLE_AIGUILLES));
        chr.write(UserPool.skillOnOffEffectOf(chr.getId(), PHANTOM_HEXA_MILLE_AIGUILLES_FORTUNE));
        chr.dispose();
    }

    // ------------------------------------------------------------------------------------------------- skills

    @Override
    public void handleSkill(Char chr, TemporaryStatManager tsm, int skillId, int slv, InPacket inPacket,
                            SkillUseInfo skillUseInfo) {
        if (isDawn(skillId)) {
            spawnDawn(chr, skillId);
        }
        castInvincibility(chr, skillId, slv, true);
        castHolding(chr, skillId);
        originCooldownAcceleration(chr, skillId);
        solHecate(chr, skillId);
    }

    /**
     * After an Origin cast GMS gives Cooldown Acceleration for its Skill.wz time: n = the Origin's cast animation (its
     * Holding time, ms), which comes off the cooldown of a listed skill used meanwhile.
     */
    private static void originCooldownAcceleration(Char chr, int skillId) {
        int ms = SixthJobSkills.holdingMs(skillId);
        SkillInfo si = SkillData.getSkillInfoById(COOLDOWN_ACCELERATION);
        if (!SixthJobSkills.isOrigin(skillId) || ms <= 0 || si == null) {
            return;
        }
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        tsm.putCharacterStatValue(CharacterTemporaryStat.OriginSkillCooltimeBuff,
                new Option(ms, COOLDOWN_ACCELERATION, si.getValue(time, 1)), true);
        tsm.sendSetStatPacket();
    }

    /** While Cooldown Acceleration lasts, a listed skill's cooldown is cut by the Origin's cast time (its n, ms). */
    public static int accelerateCooldown(Char chr, int skillId, int cooldownMs) {
        if (!COOLDOWN_ACCELERATED.contains(skillId)) {
            return cooldownMs;
        }
        Option o = chr.getTemporaryStatManager().getOptByCTSAndSkill(CharacterTemporaryStat.OriginSkillCooltimeBuff,
                COOLDOWN_ACCELERATION);
        return o == null ? cooldownMs : Math.max(0, cooldownMs - o.nOption);
    }

    /** 6th job skills whose data holds the caster: GMS sends Holding for the length of the action, right after the cast. */
    private static void castHolding(Char chr, int skillId) {
        int ms = SixthJobSkills.holdingMs(skillId);
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        if (ms <= 0 || tsm.hasAOptByCTSAndSkill(CharacterTemporaryStat.Holding, skillId)) {
            return;
        }
        Option o = new Option(1, skillId, ms);
        o.setInMillis(true);
        tsm.putCharacterStatValue(CharacterTemporaryStat.Holding, o, true);
        tsm.sendSetStatPacket();
    }

    /**
     * Sol Hecate (toggle): GMS sends the spirit (walks with the player, sequence attacks, no end time) and Hekate n 1;
     * the cancel request ends both. Styx: HekateStyx n 1 for 3 s.
     */
    private static void solHecate(Char chr, int skillId) {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        if (skillId == SOL_HECATE) {
            spawnHecateSpirit(chr);
            tsm.putCharacterStatValue(CharacterTemporaryStat.Hekate, new Option(1, skillId, 0));
            tsm.putCharacterStatValue(CharacterTemporaryStat.IndieBuffIcon, new Option(1, skillId, 0), true);
            tsm.sendSetStatPacket();
        } else if (skillId == SOL_HECATE_STYX) {
            Option o = new Option(1, SOL_HECATE_STYX_SEED, HECATE_STYX_MS);
            o.setInMillis(true);
            tsm.putCharacterStatValue(CharacterTemporaryStat.HekateStyx, o);
            tsm.sendSetStatPacket();
        }
    }

    /** Puts Sol Hecate's spirit out, taking off the one already out. */
    private static void spawnHecateSpirit(Char chr) {
        Field field = chr.getField();
        if (field == null) {
            return;
        }
        Summon summon = Summon.getSummonByNoCTS(chr, SOL_HECATE, Math.max(1, chr.getSkillLevel(SOL_HECATE)));
        summon.setSummonTerm(0);
        summon.setMoveAbility(MoveAbility.Walk);
        summon.setAssistType(AssistType.SequenceAttack);
        summon.setFlyMob(false);
        field.spawnSummonAndRemoveOld(summon);
    }

    /** @return the character's Sol Hecate spirit in its field, or null */
    static Summon hecateSpirit(Char chr) {
        Field field = chr.getField();
        return field == null ? null : field.getSummonByChrAndSkillId(chr, SOL_HECATE);
    }

    /**
     * A new Sol Hecate skin is worn: the spirit already out goes and a new one comes out in the new skin. The client
     * reads the worn skin when the spirit first plays each of its moves (272.1 0x1445e9a40) and keeps it, so the
     * spirit that was out kept the old skin for the moves it had shown and took the new one for the rest.
     *
     * @return whether a spirit was out
     */
    public static boolean refreshHecateSpirit(Char chr) {
        if (hecateSpirit(chr) == null) {
            return false;
        }
        spawnHecateSpirit(chr);
        return true;
    }

    /**
     * Sol Hecate's periodic volley: the client asks for it from the spirit, and GMS answers with its bulletCount of
     * Sol Erda particles around the spirit, all on the strongest mob in range; the particles' hits come back as attacks.
     */
    public static void hecateParticles(Char chr, Summon spirit) {
        Field field = chr.getField();
        SkillInfo hecate = SkillData.getSkillInfoById(SOL_HECATE);
        SkillInfo particle = SkillData.getSkillInfoById(SOL_ERDA_PARTICLE);
        SkillData.SecondAtomSpread spread = SkillData.getSecondAtomSpread(SOL_ERDA_PARTICLE);
        if (field == null || hecate == null || particle == null || particle.getSecondAtomInfos().isEmpty()
                || spread == null || hecate.getRects().isEmpty()) {
            return;
        }
        Position at = spirit.getPosition();
        Mob target = null;
        for (Mob mob : field.getMobsInRect(spirit.getRectAround(hecate.getRects().get(0)))) {
            if (target == null || mob.getMaxHp() > target.getMaxHp()) {
                target = mob;
            }
        }
        if (target == null) {
            return;
        }
        SecondAtomInfo sai = particle.getSecondAtomInfos().get(0);
        int bullets = Math.max(1, hecate.getValue(bulletCount, Math.max(1, chr.getSkillLevel(SOL_HECATE))));
        int hitVariant = Util.getRandom(HECATE_LAST_HIT_VARIANT);
        List<SecondAtom> atoms = new ArrayList<>();
        for (int i = 0; i < bullets; i++) {
            int rotation = Util.getRandom(spread.randRotate()) - spread.randRotate() / 2;
            SecondAtom atom = new SecondAtom(chr.getNewSecondAtomKey(), sai.getDataIndex(), i, chr.getId(),
                    target.getObjectId(), SOL_ERDA_PARTICLE, sai.getCreateDelay(), sai.getEnableDelay(), rotation,
                    sai.getExpire(), rotation, sai.getAttackableCount(), particleSpot(at, spread), sai.getCustomList());
            atom.setFirstAngleStart(spread.followAngle());
            atoms.add(atom.special().inGroupOf(atoms.isEmpty() ? atom.getObjectId() : atoms.get(0).getObjectId(),
                    hitVariant));
        }
        chr.spawnSecondAtoms(atoms);
    }

    private static Position particleSpot(Position around, SkillData.SecondAtomSpread spread) {
        Rect area = spread.area();
        Position spot;
        do {
            spot = new Position(around.getX() + Util.getRandom(area.getLeft(), area.getRight()),
                    around.getY() + Util.getRandom(area.getTop(), area.getBottom()));
        } while (Math.abs(spot.getX() - around.getX()) < spread.minDistance()
                && Math.abs(spot.getY() - around.getY()) < spread.minDistance());
        return spot;
    }

    /**
     * 6th job Origin/Ascent skills: invincible while casting, for the level's ndTime (ms). The client loads ndTime
     * too; the Indie stat only makes sure. A cast while it runs puts it again from the start, a hit leaves it be.
     */
    private static void castInvincibility(Char chr, int skillId, int slv, boolean cast) {
        if (!SixthJobSkills.isOriginOrAscent(skillId)) {
            return;
        }
        SkillInfo si = SkillData.getSkillInfoById(skillId);
        int lv = slv > 0 ? slv : chr.getSkillLevel(skillId);
        if (si == null || lv <= 0) {
            return;
        }
        int nd = si.getValue(ndTime, lv);
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        if (nd <= 0 || !cast && tsm.hasAOptByCTSAndSkill(CharacterTemporaryStat.IndieNotDamaged, skillId)) {
            return;
        }
        Option o = new Option(1, skillId, nd);
        o.setInMillis(true);
        tsm.putCharacterStatValue(CharacterTemporaryStat.IndieNotDamaged, o, true);
        tsm.sendSetStatPacket();
    }

    static int maxDawns(SkillInfo si, int slv) {
        return Math.max(1, Math.min(si.getValue(w, slv), si.getValue(w2, slv)));
    }

    private static List<Summon> dawnsOut(Char chr) {
        List<Summon> dawns = new ArrayList<>();
        if (chr.getField() != null) {
            for (Summon s : chr.getField().getSummons()) {
                if (s.getChr() == chr && isDawn(s.getSkillID())) {
                    dawns.add(s);
                }
            }
        }
        return dawns;
    }

    /**
     * A Dawn cast while fewer spirits than the cap are out. The client casts Dawn by itself when hit and picks the id
     * from the spirits out (0x145622407): with two out it can name 500001003 again while that one cools down.
     */
    public static boolean isDawnCastWithFreeSlot(Char chr, int skillId) {
        SkillInfo si = SkillData.getSkillInfoById(SOL_JANUS_DAWN);
        int slv = chr.getSkillLevel(SOL_JANUS);
        return isDawn(skillId) && si != null && slv > 0 && !isDuskMode(chr) && dawnsOut(chr).size() < maxDawns(si, slv);
    }

    private void spawnDawn(Char chr, int castId) {
        Field field = chr.getField();
        int slv = chr.getSkillLevel(SOL_JANUS);
        SkillInfo si = SkillData.getSkillInfoById(SOL_JANUS_DAWN);
        // no form of Sol Janus works on boss maps
        if (field == null || slv <= 0 || si == null || isDuskMode(chr) || field.isBossSpawned()) {
            return;
        }
        int max = maxDawns(si, slv);
        List<Summon> dawns = dawnsOut(chr);
        while (dawns.size() >= max) {
            field.removeSummon(dawns.remove(0)); // the oldest
        }
        // one spirit per Dawn id: the one cast if it isn't out, else the first that isn't
        int summonId = castId;
        if (dawns.stream().anyMatch(d -> d.getSkillID() == castId)) {
            for (int id : new int[]{SOL_JANUS_DAWN, SOL_JANUS_DAWN_2, SOL_JANUS_DAWN_3}) {
                if (dawns.stream().noneMatch(d -> d.getSkillID() == id)) {
                    summonId = id;
                    break;
                }
            }
        }
        // each spirit's id waits out the 60 s itself (a cast that came past the check doesn't set it)
        chr.addSkillCoolTime(summonId, si.getValue(cooltime, slv) * MS_PER_SECOND);
        Summon summon = Summon.getSummonBy(chr, summonId, slv);
        summon.setMoveAction((byte) 4);
        summon.setAssistType(AssistType.Attack);
        summon.setMoveAbility(MoveAbility.Stop);
        summon.setFlyMob(false);
        field.spawnSummon(summon);
        if (summonId == castId) {
            return;
        }
        // GMS: an icon per spirit, from that spirit's id
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        tsm.putCharacterStatValue(CharacterTemporaryStat.IndieBuffIcon,
                new Option(1, summonId, si.getValue(time, slv)), true);
        tsm.sendSetStatPacket();
    }

    @Override
    public void handleAttack(Client c, AttackInfo attackInfo) {
        if (attackInfo != null && attackInfo.skillId > 0) {
            castInvincibility(chr, attackInfo.skillId, attackInfo.slv, false);
        }
        afterimageRestore(attackInfo);
        if (attackInfo != null && attackInfo.skillId == SOL_HECATE_STYX_BIND) {
            hecateBind(attackInfo);
        }
        if (attackInfo == null || attackInfo.skillId == SOL_JANUS_DUSK || isDawn(attackInfo.skillId)
                || attackInfo.mobAttackInfo == null || attackInfo.mobAttackInfo.isEmpty()) {
            return;
        }
        duskVolley();
    }

    /**
     * Sol Hecate: Charon, called for a lethal hit: while the spirit is out and its level opens Charon, the hit is
     * negated for the skill's time and Charon waits out its cooldown. True when it fired.
     */
    public static boolean negateFatalDamage(Char chr) {
        SkillInfo charon = SkillData.getSkillInfoById(SOL_HECATE_CHARON);
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        if (charon == null || !tsm.hasStat(CharacterTemporaryStat.Hekate) || chr.hasSkillOnCooldown(SOL_HECATE_CHARON)
                || chr.getSkillLevel(SOL_HECATE) < charon.getReqSkills().getOrDefault(SOL_HECATE, Integer.MAX_VALUE)) {
            return false;
        }
        int slv = Math.max(1, chr.getSkillLevel(SOL_HECATE));
        Option o = new Option(1, SOL_HECATE_CHARON, charon.getValue(time, slv) * MS_PER_SECOND);
        o.setInMillis(true);
        tsm.putCharacterStatValue(CharacterTemporaryStat.IndieNotDamaged, o, true);
        tsm.sendSetStatPacket();
        chr.addSkillCoolTime(SOL_HECATE_CHARON, charon.getValue(cooltime, slv) * MS_PER_SECOND);
        return true;
    }

    /** Styx's wave binds every mob it hits for the bind skill's time; a bound mob then resists Styx for subTime. */
    private void hecateBind(AttackInfo attackInfo) {
        SkillInfo si = SkillData.getSkillInfoById(SOL_HECATE_STYX_BIND);
        if (si == null || attackInfo.mobAttackInfo == null || attackInfo.mobAttackInfo.isEmpty()) {
            return;
        }
        Option o = new Option();
        o.nOption = 1;
        o.rOption = SOL_HECATE_STYX_BIND;
        o.tOption = si.getValue(time, Math.max(1, attackInfo.slv));
        o.mobStunSkillCooldown = si.getValue(subTime, Math.max(1, attackInfo.slv)) * MS_PER_SECOND;
        DebuffUtil.applyDebuffOnMobs(chr, MobStat.Freeze, o, attackInfo.getMobIds());
    }

    /** Afterimage of the Otherworld (V and HEXA): while it stands, prop% per attack to restore u% Max HP, w% Max MP. */
    private void afterimageRestore(AttackInfo attackInfo) {
        if (attackInfo == null || attackInfo.mobAttackInfo == null || attackInfo.mobAttackInfo.isEmpty()) {
            return;
        }
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        int skillId = tsm.hasAOptByCTSAndSkill(CharacterTemporaryStat.IndieCrDmg, HEXA_AFTERIMAGE) ? HEXA_AFTERIMAGE
                : tsm.hasAOptByCTSAndSkill(CharacterTemporaryStat.IndieCrDmg, AFTERIMAGE) ? AFTERIMAGE : 0;
        int slv = skillId == 0 ? 0 : chr.getSkillLevel(skillId);
        SkillInfo si = skillId == 0 ? null : SkillData.getSkillInfoById(skillId);
        if (si == null || slv <= 0 || !Util.succeedProp(si.getValue(prop, slv))) {
            return;
        }
        int hp = (int) ((long) chr.getMaxHP() * si.getValue(u, slv) / 100);
        int mp = (int) ((long) chr.getMaxMP() * si.getValue(w, slv) / 100);
        if (hp > 0) {
            chr.heal(hp);
        }
        if (mp > 0) {
            chr.healMP(mp);
        }
    }

    private void duskVolley() {
        Field field = chr.getField();
        if (!chr.hasSkill(SOL_JANUS) || chr.hasSkillOnCooldown(SOL_JANUS_DUSK) || !isDuskMode(chr)
                || field == null || field.isBossSpawned()) {
            return;
        }
        SkillInfo si = SkillData.getSkillInfoById(SOL_JANUS_DUSK);
        if (si == null || si.getSecondAtomInfos().isEmpty() || si.getRects().isEmpty()) {
            return;
        }
        int slv = chr.getSkillLevel(SOL_JANUS);
        Rect rect = chr.getRectAround(new Rect(-DUSK_RANGE, -DUSK_RANGE, DUSK_RANGE, DUSK_RANGE));
        List<Integer> targets = new ArrayList<>();
        for (Mob mob : field.getMobsInRect(rect)) {
            targets.add(mob.getObjectId());
        }
        Rect area = chr.getRectAround(si.getRects().get(0));
        SecondAtomInfo sai = si.getSecondAtomInfos().get(0);
        int bullets = Math.max(1, si.getValue(bulletCount, slv));
        List<SecondAtom> atoms = new ArrayList<>();
        for (int i = 0; i < bullets; i++) {
            Position spot = new Position(Util.getRandomInclUpperBound(area.getLeft(), area.getRight()),
                    Util.getRandomInclUpperBound(area.getTop(), area.getBottom()));
            atoms.add(duskCrystal(chr.getNewSecondAtomKey(), i, chr.getId(), targets, sai, spot));
        }
        chr.spawnSecondAtoms(atoms);
        field.broadcastPacket(UserRemote.effect(chr.getId(),
                Effect.skillUse(SOL_JANUS_DUSK, chr.getLevel(), DUSK_EFFECT_LEVEL, 0)), chr);
        int hpCost = si.getValue(hpCon, slv);
        if (hpCost > 0 && chr.getHP() > hpCost) {
            chr.heal(-hpCost);
        }
        chr.addSkillCoolTime(SOL_JANUS_DUSK, Math.max(1, si.getValue(cooltime, slv)) * MS_PER_SECOND);
    }

    /**
     * One crystal of a Dusk volley as GMS sends it: numbered from 0, at its own spot, aimed at the mobs in range one
     * after the other (starting over when there are fewer mobs than crystals), at nothing when no mob is in range.
     */
    static SecondAtom duskCrystal(int objectId, int index, int chrId, List<Integer> targets, SecondAtomInfo sai,
                                  Position spot) {
        int target = targets.isEmpty() ? 0 : targets.get(index % targets.size());
        return new SecondAtom(objectId, sai.getDataIndex(), index, chrId, target, SOL_JANUS_DUSK,
                sai.getCreateDelay(), sai.getEnableDelay(), sai.getRotate(), sai.getExpire(), 0,
                sai.getAttackableCount(), spot, sai.getCustomList()).withoutGroup();
    }

    @Override
    public void handleHit(Client c, HitInfo hitInfo) {

    }

    @Override
    public void handleRemoveCTS(CharacterTemporaryStat cts, Option o) {
        if (cts == CharacterTemporaryStat.Hekate && chr.getField() != null) {
            for (Summon s : new ArrayList<>(chr.getField().getSummons())) {
                if (s.getChr() == chr && s.getSkillID() == SOL_HECATE) {
                    chr.getField().removeSummon(s);
                }
            }
        }
    }

    @Override
    public void handleChangeHP(int curHP, int newHP) {

    }

    @Override
    public void handleChangeMP(int curMP, int newMP) {

    }
}
