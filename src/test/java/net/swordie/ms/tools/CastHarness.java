package net.swordie.ms.tools;

import net.swordie.ms.client.Account;
import net.swordie.ms.client.Client;
import net.swordie.ms.client.User;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.MonsterCollection;
import net.swordie.ms.client.character.JobStarterKit;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.hexa.HexaModule;
import net.swordie.ms.client.character.avatar.AvatarLook;
import net.swordie.ms.client.character.avatar.EarStyle;
import net.swordie.ms.client.character.commands.AdminCommands;
import net.swordie.ms.client.character.damage.DamageCalc;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.client.character.skills.vmatrix.V271Matrix;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat;
import net.swordie.ms.client.jobs.Job;
import net.swordie.ms.client.jobs.Zero;
import net.swordie.ms.client.jobs.legend.Aran;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.client.character.skills.temp.V271LocalStatsReader;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.Packet;
import net.swordie.ms.connection.db.IdAssigner;
import net.swordie.ms.constants.HexaConstants;
import net.swordie.ms.constants.ItemConstants;
import net.swordie.ms.constants.JobConstants;
import net.swordie.ms.constants.SkillConstants;
import net.swordie.ms.handlers.executors.EventManager;
import net.swordie.ms.util.Util;
import net.swordie.ms.loaders.HexaCoreData;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.handlers.header.InHeader;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.handlers.user.AttackHandler;
import net.swordie.ms.handlers.user.SkillHandler;
import net.swordie.ms.life.Life;
import net.swordie.ms.life.Summon;
import net.swordie.ms.life.Wreckage;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.life.movement.MovementInfo;
import net.swordie.ms.loaders.DropData;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.MobData;
import net.swordie.ms.util.Position;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.world.World;
import net.swordie.ms.world.WorldType;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.world.field.fieldownership.FieldOwnershipManager;

import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ScheduledFuture;
import java.util.function.Consumer;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import org.mockito.MockedStatic;

import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Runs skill casts and attacks through the real handlers with no server: `CastHarness spec out`. A spec line (tab
 * separated) is kind (cast, prepare, or attack:USER_MELEE_ATTACK and the like), job, level, skill id, skill level, request hex
 * without the opcode, mobs as oid:template pairs (optional), character id (optional),
 * a prepare request to run first (optional, for an attack that follows one), the stats the character already holds
 * (optional, stat|skill|n|duration ms entries joined by semicolons), the cooldowns it was waiting out (optional,
 * skill|ms left entries joined by semicolons), whether random procs fire (1; default they never do), and the cooldown
 * end around the cast (pre: the skill's last cooldown ended just before the request; a number: run the events
 * due within that many milliseconds after it), the prepare stop the client sent right after the attack (optional), and
 * the combo count the character had (optional, Aran's gauge), and the mobs' HP (optional; by default no hit kills them).
 * The other random numbers are seeded. The output has BEGIN n, INFO n
 * text, PKT n SELF|OTHER opcode payload-hex, ERR n text and END n lines.
 */
public final class CastHarness {

    private static final int FIELD_ID = 100000000;
    private static final int CASTER_ID = 1000001;
    private static final int OBSERVER_ID = 1000002;
    private static final int DEFAULT_MOB = 100100;
    private static final int DEFAULT_MOB_OID = 5000001;
    private static final int MOB_X = 150;
    /** the given hits would kill the mob, and its death drops and exp need a database: it stays alive */
    private static final long MOB_HP = Long.MAX_VALUE / 4;
    private static final int OPCODE_BYTES = 2;
    private static final int ZERO_DOUBLE_TIME_LEVEL = 100;
    private static final int RESOURCE = 100000;
    private static final int TRACE_FRAMES = 14;
    private static final int V_SKILL_LEVEL = 200;
    private static final int DAMAGE_SEED = 1;
    private static final long RANDOM_SEED = 1L;
    private static final int PERCENT = 100;
    private static final int LINK_PART_LEVEL = 2;
    private static final int SKILL_JOB_DIVISOR = 10000;
    private static final int LINK_JOB = 8000, LINK_JOB_2 = 8001;
    private static final int[] STACKING_LINKS = {Job.INVINCIBLE_BELIEF, Job.EMPIRICAL_KNOWLEDGE, Job.ADVENTURERS_CURIOSITY,
            Job.THIEFS_CUNNING, Job.PIRATE_BLESSING, 80000055, 80000329, 80010486};
    private static final String ATTACK_PREFIX = "attack:";
    private static final byte[] SKILL_SYSTEM_MARK = "Skill System".getBytes(StandardCharsets.US_ASCII);
    private static final String HELD_ENTRY_SEPARATOR = ";";
    private static final String HELD_FIELD_SEPARATOR = "[|]";
    private static final String COOLDOWN_ENDED_BEFORE = "pre";
    private static final long DUE_SLACK_MS = 100;
    private static final double DUE_SLACK_RATIO = 0.35;
    /** -Dharness.olderAttacks=true: the requests come from GMS 271.5 */
    private static final boolean OLDER_ATTACKS = Boolean.getBoolean("harness.olderAttacks");
    private static boolean procsFire;
    /** Job's counts of attacks toward a buff (Elementalism) */
    private static final List<String> ATTACK_COUNTERS = List.of("elementalismCount");
    private static long mobHp;
    private static final String NO_V_SKILLS = "-";
    private static final int WRECKAGE_MS = 60_000;
    private static final int V_SKILL_FIRST = 400_000_000;
    private static final int V_SKILL_END = 500_000_000;
    /** how long the last spec line's request took in its handler */
    private static long handlerNanos;
    /** whether Util's clock stops when an attack is handled */
    private static boolean freezeAtAttack;
    /** the time Util reads from the last attack on (null: the real clock) */
    private static Long attackClock;
    /** runs on the character right before each attack is handled (what a login would have read by then) */
    private static Consumer<Char> beforeAttack = chr -> {
    };
    /** opcode and send time of each packet the handler sent */
    private static final List<long[]> SENT_AT = new ArrayList<>();
    private static boolean capturing;
    private static final List<Object[]> CAPTURED = new ArrayList<>();

    private static final int[] BEGINNER_JOBS = {0, 1000, 2000, 2001, 2002, 2003, 2004, 2005, 3000, 3001, 3002, 4001, 4002,
            5000, 6000, 6001, 6002, 6003, 10000, 11000, 14000, 15000, 15001, 15002, 15003, 16000, 16001, 16002, 17000, 17001,
            18000, 18001};

    private CastHarness() {
    }

    /** A sink line holding the caster's buff set packet when the client would misread it: the reason, else null. */
    static String malformedStatSet(String sinkLine) {
        String[] f = sinkLine.split("\t", -1);
        if (f.length < 3 || Integer.parseInt(f[1]) != OutHeader.TEMPORARY_STAT_SET.getValue()) {
            return null;
        }
        try {
            V271LocalStatsReader.checkSetPacket(HexFormat.of().parseHex(f[2]));
            return null;
        } catch (V271LocalStatsReader.Malformed e) {
            return e.getMessage();
        }
    }

    static Char newChar(int id, int level, List<String> sink, String who) {
        Char chr = new Char();
        chr.setId(id);
        chr.setSkills(ConcurrentHashMap.newKeySet());
        chr.setAvatarData(new AvatarData());
        var look = new AvatarLook(true);
        look.setEarStyle(EarStyle.Normal);
        chr.getAvatarData().setAvatarLook(look);
        var zeroLook = new AvatarLook(true);
        zeroLook.setEarStyle(EarStyle.Normal);
        chr.getAvatarData().setZeroAvatarLook(zeroLook);
        CharacterStat cs = new CharacterStat(true);
        chr.getAvatarData().setCharacterStat(cs);
        cs.setLevel(level);
        cs.setName(who);
        cs.setMaxHp(RESOURCE);
        cs.setHp(RESOURCE);
        cs.setMaxMp(RESOURCE);
        cs.setMp(RESOURCE);
        chr.setTemporaryStatManager(new TemporaryStatManager(chr));
        Client client = mock(Client.class);
        doAnswer(inv -> {
            if (inv.getArgument(0) instanceof OutPacket p) {
                byte[] data = p.getData();
                int op = (data[0] & 0xff) | ((data[1] & 0xff) << 8);
                sink.add(who + "\t" + op + "\t" + HexFormat.of().formatHex(data, OPCODE_BYTES, data.length));
                SENT_AT.add(new long[]{op, System.nanoTime()});
            }
            return null;
        }).when(client).write(any(Packet.class));
        World world = mock(World.class);
        when(world.getWorldType()).thenReturn(WorldType.Normal);
        when(world.getWorldId()).thenReturn(WorldId.Bera);
        when(client.getWorld()).thenReturn(world);
        when(client.getChr()).thenReturn(chr);
        chr.setQuestManager(new QuestManager(chr));
        presetLazy(chr, "skillCoolTimes", new ConcurrentHashMap<Integer, Long>());
        presetLazy(chr, "hexaStats", new CopyOnWriteArrayList<>());
        presetLazy(chr, "hexaSkills", new CopyOnWriteArrayList<>());
        presetLazy(chr, "erdaLinkStones", new CopyOnWriteArrayList<>());
        presetLazy(chr, "ignoredItems", ConcurrentHashMap.<Integer>newKeySet());
        presetLazy(chr, "potentials", ConcurrentHashMap.newKeySet());
        chr.setUser(mock(User.class, RETURNS_DEEP_STUBS));
        presetLazy(chr, "online", true);
        chr.setClient(client);
        Account account = mock(Account.class);
        when(account.getMonsterCollection()).thenReturn(new MonsterCollection());
        chr.setAccount(account);
        chr.setPosition(new Position(0, 0));
        for (InvType type : List.of(InvType.EQUIPPED, InvType.EQUIP, InvType.CONSUME, InvType.ETC, InvType.INSTALL, InvType.CASH)) {
            chr.getInventoryByType(type).setChr(chr);
        }
        return chr;
    }

    private static void run(int n, String[] f, PrintStream out) {
        Util.random.setSeed(RANDOM_SEED);
        List<String> sink = new ArrayList<>();
        String kind = f[0];
        int job = Integer.parseInt(f[1]);
        int level = Integer.parseInt(f[2]);
        int skillId = Integer.parseInt(f[3]);
        int slv = Integer.parseInt(f[4]);
        byte[] request = HexFormat.of().parseHex(f[5]);
        String mobs = f.length > 6 ? f[6] : "";
        int charId = f.length > 7 && !f[7].isBlank() ? Integer.parseInt(f[7]) : CASTER_ID;
        String prepare = f.length > 8 ? f[8] : "";
        String held = f.length > 9 ? f[9] : "";
        String cooling = f.length > 10 ? f[10] : "";
        procsFire = f.length > 11 && f[11].equals("1");
        String cooldownEnd = f.length > 12 ? f[12] : "";
        String prepareStop = f.length > 13 ? f[13] : "";
        String combo = f.length > 14 ? f[14] : "";
        mobHp = f.length > 15 && !f[15].isBlank() ? Long.parseLong(f[15]) : MOB_HP;
        String summons = f.length > 16 ? f[16] : "";
        String vSkills = f.length > 17 ? f[17] : "";
        String wreckages = f.length > 18 ? f[18] : "";
        String learned = f.length > 19 ? f[19] : "";
        String lastMove = f.length > 20 ? f[20] : "";
        boolean endedBefore = cooldownEnd.equals(COOLDOWN_ENDED_BEFORE);
        long advance = !cooldownEnd.isBlank() && !endedBefore ? Long.parseLong(cooldownEnd) : 0;
        capturing = advance > 0;
        CAPTURED.clear();
        boolean wrongBlockTail = kind.startsWith(ATTACK_PREFIX) && hasWrongBlockTail(request);
        if (wrongBlockTail) {
            Arrays.fill(request, InPacket.SHORT_FIRST_BLOCK, request.length, (byte) 0);
        }
        InPacket attackPacket = OLDER_ATTACKS ? new OlderAttackInPacket(request) : new InPacket(request);
        out.println("BEGIN\t" + n);
        try {
            Field field = new Field(FIELD_ID);
            field.setFieldOwnershipManager(new FieldOwnershipManager(field));
            Char chr = newChar(charId, level, sink, "SELF");
            Char observer = newChar(OBSERVER_ID, level, sink, "OTHER");
            chr.setField(field);
            observer.setField(field);
            chr.setJob(job);
            AdminCommands.MaxSkills.execute(chr, new String[]{"maxskills"});
            addBeginnerSkills(chr, job);
            addLevelGranted(chr, job, level);
            setLinkLevels(chr);
            if (level >= V_SKILL_LEVEL && chr.getJobHandler() != null) {
                chr.getJobHandler().GiveVSkills(chr);
                // a v272 character's V skills come from its V Matrix cores, as !maxv opens them
                V271Matrix.maxAll(chr);
                keepVSkills(chr, vSkills, skillId);
            }
            addSixthJobNodes(chr, job, level);
            keepLearnedLevels(chr, learned, skillId);
            equipKit(chr, job, out, n);
            chr.initBaseStats();
            chr.setDamageCalc(new DamageCalc(chr, DAMAGE_SEED, DAMAGE_SEED, DAMAGE_SEED));
            Skill own = chr.getSkill(skillId, true);
            if (own != null && slv > 0) {
                own.setCurrentLevel(slv);
            } else if (own != null && own.getCurrentLevel() <= 0) {
                own.setCurrentLevel(own.getMaxLevel());
            }
            field.getChars().add(chr);
            field.getChars().add(observer);
            spawnMobs(field, mobs);
            applyHeld(chr, held, out, n);
            if (chr.getJobHandler() != null) {
                chr.getJobHandler().onWarp(null, field);
            }
            if (procsFire && chr.getJobHandler() != null) {
                fillAttackCounters(chr.getJobHandler());
            }
            if (!combo.isBlank() && chr.getJobHandler() instanceof Aran aran) {
                aran.setComboAndBroadcast(Integer.parseInt(combo));
            }
            applyCooldowns(chr, cooling);
            spawnSummons(chr, field, summons, out, n);
            spawnWreckages(chr, field, wreckages, out, n);
            faceAsLogged(chr, lastMove, out, n);
            if (wrongBlockTail) {
                out.println("INFO\t" + n + "\trequest bytes from " + InPacket.SHORT_FIRST_BLOCK + " on zeroed: they are decrypted with the wrong first block");
            }
            sink.clear();
            out.println("INFO\t" + n + "\tjob=" + chr.getJob() + " handler="
                    + (chr.getJobHandler() == null ? null : chr.getJobHandler().getClass().getSimpleName())
                    + " skillLevel=" + chr.getSkillLevel(skillId) + " mobs=" + field.getLifes().size());
            if (!prepare.isBlank()) {
                SkillHandler.handleUserSkillPrepareStart(chr, new InPacket(HexFormat.of().parseHex(prepare)));
                // a cast's prepare came just before it, so the answer to the start is part of what the cast gets back
                if (!kind.equals("cast")) {
                    sink.clear();
                }
            }
            if (endedBefore) {
                expireOwnCooldown(chr, skillId);
            }
            if (kind.equals("cast")) {
                SkillHandler.handleUserSkillUseRequest(chr.getClient(), new InPacket(request));
            } else if (kind.equals("prepare")) {
                SkillHandler.handleUserSkillPrepareStart(chr, new InPacket(request));
            } else {
                beforeAttack.accept(chr);
                SENT_AT.clear();
                attackClock = freezeAtAttack ? System.currentTimeMillis() : null;
                long start = System.nanoTime();
                SENT_AT.add(new long[]{-1, start});
                AttackHandler.handleAttack(chr, attackPacket, InHeader.valueOf(kind.substring(ATTACK_PREFIX.length())));
                handlerNanos = System.nanoTime() - start;
            }
            if (!prepareStop.isBlank()) {
                SkillHandler.handleUserSkillPrepareStop(chr, new InPacket(HexFormat.of().parseHex(prepareStop)),
                        InHeader.USER_SKILL_PREPARE_STOP);
            }
            runDueEvents(advance);
        } catch (Throwable t) {
            out.println("ERR\t" + n + "\t" + t.getClass().getSimpleName() + ": " + t.getMessage() + " @ " + where(t)
                    + " (request read to byte " + (request.length - attackPacket.getUnreadAmount()) + " of " + request.length + ")");
        }
        for (String line : sink) {
            out.println("PKT\t" + n + "\t" + line);
            String malformed = malformedStatSet(line);
            if (malformed != null) {
                out.println("BAD\t" + n + "\tTEMPORARY_STAT_SET the client cannot read: " + malformed);
            }
        }
        out.println("END\t" + n);
    }

    /**
     * A "Skill System" attack longer than the first block is encrypted with a 1452-byte first block, and GMS holds it
     * decrypted with the default one: its bytes from 1452 on are noise. The handler's reply never reads them.
     */
    static boolean hasWrongBlockTail(byte[] request) {
        if (request.length <= InPacket.SHORT_FIRST_BLOCK) {
            return false;
        }
        for (int i = 0; i + SKILL_SYSTEM_MARK.length <= InPacket.SHORT_FIRST_BLOCK; i++) {
            if (Arrays.equals(request, i, i + SKILL_SYSTEM_MARK.length, SKILL_SYSTEM_MARK, 0, SKILL_SYSTEM_MARK.length)) {
                return true;
            }
        }
        return false;
    }

    /**
     * The skills MaxSkills leaves out: the job's beginner (Zero's Double Time, a race's own basics) and the invisible ones
     * of the job path, which a real character gets from level-up and quest rewards.
     */
    static void addBeginnerSkills(Char chr, int job) {
        Set<Integer> roots = new HashSet<>();
        for (int beginner : BEGINNER_JOBS) {
            if (JobConstants.isMatchingForBeginnerjob(job, beginner)) {
                roots.add(beginner);
            }
        }
        roots.add(job);
        roots.add(job - 1);
        roots.add(job - 2);
        roots.add(job / 100 * 100);
        for (int root : roots) {
            for (Skill skill : SkillData.getSkillsByJob((short) root)) {
                addMaxed(chr, skill);
            }
            SkillData.getSkillInfos().forEach((id, si) -> {
                if (si.getRootId() == root && chr.getSkill(id) == null) {
                    Skill skill = SkillData.getSkillDeepCopyById(id);
                    if (skill != null) {
                        addMaxed(chr, skill);
                    }
                }
            });
        }
    }

    /** A character past the 6th job carries its HEXA nodes: every node of the job (Origin, masteries, boosts, Sol Janus and the other common ones) at its top level */
    private static void addSixthJobNodes(Char chr, int job, int level) {
        if (level < HexaConstants.SIXTH_JOB_LEVEL || !HexaCoreData.hasJobCores(job)) {
            return;
        }
        for (int coreId : HexaCoreData.getJobCores(job)) {
            HexaCoreData.SkillCore core = HexaCoreData.getSkillCore(coreId);
            if (core != null) {
                HexaModule.setNodeLevel(chr, coreId, core.maxLevel);
            }
        }
    }

    /** Zero's level-up hands out Double Time at 100; Skill.wz holds no node for it */
    private static void addLevelGranted(Char chr, int job, int level) {
        if (JobConstants.isZero((short) job) && level >= ZERO_DOUBLE_TIME_LEVEL && !chr.hasSkill(Zero.DOUBLE_TIME)) {
            chr.removeSkill(Zero.DOUBLE_TIME);
            chr.addSkill(Zero.DOUBLE_TIME, 1, 1);
        }
    }

    /** MaxSkills maxes every part of a stacking link; a character carries a few levels of each */
    private static void setLinkLevels(Char chr) {
        for (int link : STACKING_LINKS) {
            for (int part : SkillConstants.getOriginAndLinkByStackingLink(link)) {
                Skill skill = chr.getSkill(part);
                if (skill != null) {
                    skill.setCurrentLevel(LINK_PART_LEVEL);
                }
            }
        }
    }

    private static void addMaxed(Char chr, Skill skill) {
        if (chr.getSkill(skill.getSkillId()) == null) {
            skill.setCurrentLevel(Math.max(1, skill.getMaxLevel()));
            skill.setMasterLevel(Math.max(1, skill.getMaxLevel()));
            chr.addSkill(skill);
        }
    }

    /** the summons the given character had out (skill|level): ones a skill's hits look for, such as Elemental Radiance's circle */
    /** Evan's Magic Debris pieces on the map before the request ("skill|type;..."), left by earlier attacks */
    static void spawnWreckages(Char chr, Field field, String wreckages, PrintStream out, int n) {
        int spawned = 0;
        for (String entry : wreckages.split(HELD_ENTRY_SEPARATOR)) {
            if (entry.isBlank()) {
                continue;
            }
            String[] p = entry.split(HELD_FIELD_SEPARATOR);
            field.spawnWreckage(chr, Wreckage.getWreckageBy(chr, Integer.parseInt(p[0]), chr.getPosition(),
                    WRECKAGE_MS, Integer.parseInt(p[1])));
            spawned++;
        }
        if (spawned > 0) {
            out.println("INFO	" + n + "	wreckages out: " + spawned);
        }
    }

    static void spawnSummons(Char chr, Field field, String summons, PrintStream out, int n) {
        int spawned = 0;
        for (String entry : summons.split(HELD_ENTRY_SEPARATOR)) {
            if (entry.isBlank()) {
                continue;
            }
            String[] p = entry.split(HELD_FIELD_SEPARATOR);
            int skillId = Integer.parseInt(p[0]);
            int slv = Math.max(1, Integer.parseInt(p[1]));
            Summon summon = Summon.getSummonByNoCTS(chr, skillId, slv);
            summon.setPosition(chr.getPosition());
            field.spawnSummon(summon);
            spawned++;
        }
        if (spawned > 0) {
            out.println("INFO	" + n + "	summons out: " + spawned);
        }
    }

    /** the stats the given character already carried: put like a skill put them, with the duration their packet carried */
    static void applyHeld(Char chr, String held, PrintStream out, int n) {
        int applied = 0;
        for (String entry : held.split(HELD_ENTRY_SEPARATOR)) {
            if (entry.isBlank()) {
                continue;
            }
            String[] p = entry.split(HELD_FIELD_SEPARATOR);
            try {
                Option o = new Option(Integer.parseInt(p[2]), Integer.parseInt(p[1]), Integer.parseInt(p[3]));
                o.setInMillis(true);
                CharacterTemporaryStat stat = CharacterTemporaryStat.valueOf(p[0]);
                if (stat == CharacterTemporaryStat.Dice) {
                    o.dOption = chr.getTemporaryStatManager().throwDice(o.nOption);
                }
                chr.getTemporaryStatManager().putCharacterStatValue(stat, o, true);
                applied++;
            } catch (RuntimeException e) {
                out.println("INFO\t" + n + "\theld not applied: " + entry + " " + e);
            }
        }
        chr.getTemporaryStatManager().getNewStats().clear();
        if (applied > 0) {
            out.println("INFO\t" + n + "\theld applied=" + applied);
        }
    }

    /** the skill's last cooldown ended just before the request: the server's own end announcement goes out first */
    private static void expireOwnCooldown(Char chr, int skillId) throws ReflectiveOperationException {
        long ended = Util.getCurrentTimeLong() - 1;
        chr.getSkillCoolTimes().put(skillId, ended);
        var announce = Char.class.getDeclaredMethod("announceCooltimeEnd", int.class, long.class);
        announce.setAccessible(true);
        announce.invoke(chr, skillId, ended);
    }

    /** the scheduled events the cast set up that fall due within the cast window, run in due order (cooldown ends, buff ends) */
    private static void runDueEvents(long advance) {
        capturing = false;
        if (advance <= 0) {
            return;
        }
        long limit = (long) (advance * (1 + DUE_SLACK_RATIO)) + DUE_SLACK_MS;
        List<Object[]> due = new ArrayList<>(CAPTURED);
        due.sort((a, b) -> Long.compare((long) a[1], (long) b[1]));
        for (Object[] event : due) {
            if ((long) event[1] <= limit) {
                ((Runnable) event[0]).run();
            }
        }
    }

    /** the cooldowns the given character was still waiting out: skill|milliseconds left entries joined by semicolons */
    static void applyCooldowns(Char chr, String cooling) {
        for (String entry : cooling.split(HELD_ENTRY_SEPARATOR)) {
            if (!entry.isBlank()) {
                String[] p = entry.split(HELD_FIELD_SEPARATOR);
                chr.getSkillCoolTimes().put(Integer.parseInt(p[0]), Util.getCurrentTimeLong() + Long.parseLong(p[1]));
            }
        }
    }

    /** the class's starter weapon and secondary, worn like the test characters wear them */
    private static void equipKit(Char chr, int job, PrintStream out, int n) {
        try {
            var assigner = Item.class.getDeclaredField("idAssigner");
            assigner.setAccessible(true);
            assigner.set(null, mock(IdAssigner.class));
            int gender = chr.getAvatarData().getCharacterStat().getGender();
            for (var item : JobStarterKit.getKit((short) job)) {
                if (item == null || !ItemConstants.isEquip(item.getItemId())) {
                    continue;
                }
                var equip = ItemData.getEquipDeepCopy(item.getItemId(), false);
                if (equip != null) {
                    chr.addItemToInventory(InvType.EQUIP, equip, false);
                    chr.equip(equip, -ItemConstants.getBodyPartFromItem(item.getItemId(), gender));
                }
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            out.println("INFO\t" + n + "\tno starter kit: " + e + " @ " + where(e));
        }
    }

    /** the all-procs run starts the job's attack counters full, so a buff that comes after so many attacks comes now */
    private static void fillAttackCounters(Job job) throws ReflectiveOperationException {
        for (String name : ATTACK_COUNTERS) {
            var f = Job.class.getDeclaredField(name);
            f.setAccessible(true);
            f.setInt(job, Integer.MAX_VALUE);
        }
    }

    /** state a character loads from the database on first use, set empty so no connection is opened */
    static void presetLazy(Char chr, String field, Object value) {
        try {
            var f = Char.class.getDeclaredField(field);
            f.setAccessible(true);
            f.set(chr, value);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Char." + field, e);
        }
    }

    /** only the V skills the given character showed (semicolon list, "-" for none); blank keeps every one */
    /** the character faces as its last movement left it (the USER_MOVE request's bytes) */
    static void faceAsLogged(Char chr, String move, PrintStream out, int n) {
        if (move.isBlank()) {
            return;
        }
        try {
            InPacket in = new InPacket(HexFormat.of().parseHex(move));
            in.decodeByte(); // field key
            in.decodeInt();
            in.decodeInt(); // tick
            in.decodeByte();
            MovementInfo movement = new MovementInfo(in);
            Life probe = new Life(0);
            probe.setMoveAction(chr.getMoveAction());
            movement.applyTo(probe);
            chr.setMoveAction(probe.getMoveAction());
            out.println("INFO	" + n + "	facing " + (chr.isLeft() ? "left" : "right") + " as the last move left it");
        } catch (RuntimeException e) {
            out.println("INFO	" + n + "	last move not read: " + e);
        }
    }

    /**
     * the levels the given character's own skill list showed (semicolon list of skill|level), its link skills too; a
     * hyper skill it doesn't list it never took. Blank keeps every skill as given.
     */
    /** a link skill the given character hasn't linked: neither it nor the stacking link it is part of was listed */
    private static boolean unlinked(int skillId, Map<Integer, Integer> levels) {
        int job = skillId / SKILL_JOB_DIVISOR;
        boolean link = job == LINK_JOB || job == LINK_JOB_2;
        for (int stacking : STACKING_LINKS) {
            for (int part : SkillConstants.getOriginAndLinkByStackingLink(stacking)) {
                if (part == skillId) {
                    if (levels.containsKey(stacking)) {
                        return false;
                    }
                    link = true;
                }
            }
        }
        return link;
    }

    static void keepLearnedLevels(Char chr, String learned, int skillId) {
        if (learned.isBlank()) {
            return;
        }
        Map<Integer, Integer> levels = new HashMap<>();
        for (String entry : learned.split(";")) {
            String[] p = entry.split("\\|");
            levels.put(Integer.parseInt(p[0]), Integer.parseInt(p[1]));
        }
        boolean listsLinks = levels.keySet().stream().anyMatch(id -> id / SKILL_JOB_DIVISOR == LINK_JOB);
        Set<Integer> had = new HashSet<>();
        for (Skill skill : chr.getSkills()) {
            int id = skill.getSkillId();
            had.add(id);
            Integer level = levels.get(id);
            if (level != null && level > 0) {
                skill.setCurrentLevel(level);
            } else if (level == null && id != skillId) {
                SkillInfo si = SkillData.getSkillInfoById(id);
                // a hyper skill it never took, or a link skill it hasn't linked
                if (si != null && si.getHyper() > 0 || listsLinks && unlinked(id, levels)) {
                    skill.setCurrentLevel(0);
                }
            }
        }
        // link skills and others the job tree doesn't give
        levels.forEach((id, level) -> {
            if (level > 0 && !had.contains(id) && SkillData.getSkillInfoById(id) != null) {
                chr.addSkill(id, level, level);
            }
        });
    }

    static void keepVSkills(Char chr, String vSkills, int skillId) {
        if (vSkills.isBlank()) {
            return;
        }
        Set<Integer> keep = new HashSet<>();
        keep.add(skillId);
        if (!vSkills.equals(NO_V_SKILLS)) {
            for (String id : vSkills.split(";")) {
                keep.add(Integer.parseInt(id));
            }
        }
        for (Skill skill : chr.getSkills()) {
            if (skill.getSkillId() >= V_SKILL_FIRST && skill.getSkillId() < V_SKILL_END && !keep.contains(skill.getSkillId())) {
                skill.setCurrentLevel(0);
            }
        }
    }

    /** the request names the oids it hits, so the mobs come as oid:template pairs, oid:template:hp for one the hit killed; none given = one default mob */
    private static void spawnMobs(Field field, String mobs) throws ReflectiveOperationException {
        List<String> pairs = mobs.isBlank() ? List.of(DEFAULT_MOB_OID + ":" + DEFAULT_MOB) : List.of(mobs.split(","));
        for (String pair : pairs) {
            String[] p = pair.split(":");
            int oid = Integer.parseInt(p[0]);
            int template = Integer.parseInt(p[1]);
            cacheNoDrops(template);
            Mob mob = MobData.getMobDeepCopyById(template);
            if (mob != null) {
                for (int revive : mob.getMobInfo().getRevives()) {
                    cacheNoDrops(revive);
                }
                mob.setPosition(new Position(MOB_X, 0));
                mob.setField(field);
                mob.setObjectId(oid);
                mob.setHp(p.length > 2 ? Long.parseLong(p[2]) : mobHp);
                field.addLife(mob);
            }
        }
    }

    /** a mob's drops come from the database; an empty cached set keeps the harness off it (a set already cached stays) */
    static void cacheNoDrops(int mobId) throws ReflectiveOperationException {
        cachedDrops().putIfAbsent(mobId, new HashSet<>());
    }

    /** the drop table a mob's death uses, in place of its database rows */
    public static void cacheDrops(int mobId, Set<?> table) throws ReflectiveOperationException {
        cachedDrops().put(mobId, new HashSet<>(table));
    }

    @SuppressWarnings("unchecked")
    private static Map<Integer, Set<Object>> cachedDrops() throws ReflectiveOperationException {
        var drops = DropData.class.getDeclaredField("drops");
        drops.setAccessible(true);
        return (Map<Integer, Set<Object>>) drops.get(null);
    }

    static String where(Throwable t) {
        StringBuilder sb = new StringBuilder();
        int shown = 0;
        for (StackTraceElement e : t.getStackTrace()) {
            if (e.getClassName().startsWith("net.swordie") && shown++ < TRACE_FRAMES) {
                sb.append(e.getClassName().replaceAll(".*[.]", "")).append('.').append(e.getMethodName()).append(':')
                        .append(e.getLineNumber()).append(' ');
            }
        }
        return sb.toString().trim();
    }

    public static void main(String[] args) throws Exception {
        List<String> lines = Files.readAllLines(Path.of(args[0]), StandardCharsets.UTF_8);
        try (PrintStream out = new PrintStream(Files.newOutputStream(Path.of(args[1])), false, StandardCharsets.UTF_8)) {
            runLines(lines, out);
        }
        System.exit(0);
    }

    public static long lastHandlerNanos() {
        return handlerNanos;
    }

    public static List<long[]> lastSendTimes() {
        return SENT_AT;
    }

    /**
     * Util's clock stops when each attack is handled, so the times the attack sends are {@link #lastAttackClock()} and
     * the events it schedules never come due.
     */
    public static void freezeClockAtAttack(boolean freeze) {
        freezeAtAttack = freeze;
        attackClock = null;
    }

    public static void beforeAttack(Consumer<Char> hook) {
        beforeAttack = hook;
    }

    public static long lastAttackClock() {
        return attackClock;
    }

    /** Runs each spec line under the harness's seeded procs, holding the timed events it asks for. */
    public static void runLines(List<String> lines, PrintStream out) {
        int n = 0;
        try (MockedStatic<Util> util = mockStatic(Util.class, CALLS_REAL_METHODS)) {
            util.when(() -> Util.succeedProp(anyInt(), anyInt())).thenAnswer(inv -> (int) inv.getArgument(0) >= (int) inv.getArgument(1)
                    || procsFire && (int) inv.getArgument(0) > 0);
            util.when(() -> Util.succeedProp(anyInt())).thenAnswer(inv -> (int) inv.getArgument(0) >= PERCENT
                    || procsFire && (int) inv.getArgument(0) > 0);
            util.when(Util::getCurrentTimeLong).thenAnswer(inv -> attackClock != null ? attackClock : inv.callRealMethod());
            util.when(Util::getCurrentTime).thenAnswer(inv -> attackClock != null ? (int) (long) attackClock : inv.callRealMethod());
            try (MockedStatic<EventManager> events = mockStatic(EventManager.class, CALLS_REAL_METHODS)) {
                events.when(() -> EventManager.addEvent(org.mockito.ArgumentMatchers.<Runnable>any(), anyLong())).thenAnswer(inv -> {
                    if (!capturing && attackClock == null) {
                        return inv.callRealMethod();
                    }
                    CAPTURED.add(new Object[]{inv.getArgument(0), inv.getArgument(1)});
                    return mock(ScheduledFuture.class);
                });
                for (String line : lines) {
                    if (line.isBlank() || line.startsWith("#")) {
                        continue;
                    }
                    run(n++, line.split("\t", -1), out);
                    out.flush();
                }
            }
        }
    }
}
