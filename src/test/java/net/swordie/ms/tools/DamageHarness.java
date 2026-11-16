package net.swordie.ms.tools;

import net.swordie.ms.client.anticheat.OffenseManager;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.damage.DamageCalc;
import net.swordie.ms.client.character.items.Equip;
import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.client.character.skills.info.AttackInfo;
import net.swordie.ms.client.character.skills.info.MobAttackInfo;
import net.swordie.ms.client.character.commands.AdminCommands;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.client.character.hexa.HexaEffects;
import net.swordie.ms.enums.BaseStat;
import net.swordie.ms.enums.Stat;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.handlers.header.InHeader;
import net.swordie.ms.handlers.user.AttackHandler;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.util.Position;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.world.field.fieldownership.FieldOwnershipManager;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.connection.db.IdAssigner;
import net.swordie.ms.loaders.MobData;
import net.swordie.ms.loaders.SkillData;

import java.io.PrintStream;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Per-hit damage check for logged GMS attacks: `DamageHarness spec out`. A spec line (tab separated) is kind
 * (attack:USER_MELEE_ATTACK and the like), job, level, skill id, skill level, request hex without the opcode, mobs as
 * oid:template pairs, character id, held stats (as CastHarness), base stats `str,dex,int,luk`, worn equips
 * `slot|itemId|key=value,...;...` (keys iStr iDex iInt iLuk iMaxHP iMaxMP iPad iMad iDef bdr imdr damR statR chuc opt0..opt6:
 * the stat totals the logged equip carried). The real attack handler decodes the request and our damage check runs on it; the
 * output has BEGIN, INFO (our totals), MOB, HIT (the logged damage and our range for it), ERR and END lines.
 */
public final class DamageHarness {

    private static final int FIELD_ID = 100000000;
    private static final int DEFAULT_MOB_OID = 5000001;
    private static final int MOB_X = 150;
    private static final long MOB_HP = Long.MAX_VALUE / 4;
    private static final int V_SKILL_LEVEL = 200;
    private static final int DAMAGE_SEED = 1;
    private static final String ATTACK_PREFIX = "attack:";
    private static final int MAX_OPTIONS = 7;
    private static final BaseStat[] REPORTED = {BaseStat.str, BaseStat.dex, BaseStat.inte, BaseStat.luk, BaseStat.pad,
            BaseStat.mad, BaseStat.damR, BaseStat.bd, BaseStat.nbd, BaseStat.ied, BaseStat.fd, BaseStat.cr,
            BaseStat.crDmg, BaseStat.mastery, BaseStat.strR, BaseStat.dexR, BaseStat.intR, BaseStat.lukR,
            BaseStat.padR, BaseStat.madR, BaseStat.addCrOnBoss};

    private DamageHarness() {
    }

    private static Object call(Object target, String name) throws ReflectiveOperationException {
        Method m = DamageCalc.class.getDeclaredMethod(name);
        m.setAccessible(true);
        return m.invoke(target);
    }

    private static void run(int n, String[] f, PrintStream out) {
        List<String> sink = new ArrayList<>();
        String kind = f[0];
        int job = Integer.parseInt(f[1]);
        int level = Integer.parseInt(f[2]);
        int skillId = Integer.parseInt(f[3]);
        int slv = Integer.parseInt(f[4]);
        byte[] request = HexFormat.of().parseHex(f[5]);
        if (CastHarness.hasWrongBlockTail(request)) {
            Arrays.fill(request, InPacket.SHORT_FIRST_BLOCK, request.length, (byte) 0);
        }
        String mobs = f[6];
        int charId = Integer.parseInt(f[7]);
        String held = f[8];
        String base = f[9];
        String equips = f[10];
        String skills = f.length > 11 ? f[11] : "";
        out.println("BEGIN\t" + n);
        try {
            Field field = new Field(FIELD_ID);
            field.setFieldOwnershipManager(new FieldOwnershipManager(field));
            Char chr = CastHarness.newChar(charId, level, sink, "SELF");
            Char observer = CastHarness.newChar(charId + 1, level, sink, "OTHER");
            chr.setField(field);
            observer.setField(field);
            chr.setJob(job);
            if (skills.isBlank()) {
                AdminCommands.MaxSkills.execute(chr, new String[]{"maxskills"});
                if (level >= V_SKILL_LEVEL && chr.getJobHandler() != null) {
                    chr.getJobHandler().GiveVSkills(chr);
                }
            } else {
                learn(chr, skills, out, n);
            }
            wear(chr, equips, out, n);
            if (!base.isBlank()) {
                String[] b = base.split(",");
                var cs = chr.getAvatarData().getCharacterStat();
                cs.setStr(Integer.parseInt(b[0]));
                cs.setDex(Integer.parseInt(b[1]));
                cs.setInt(Integer.parseInt(b[2]));
                cs.setLuk(Integer.parseInt(b[3]));
            }
            chr.initBaseStats();
            OffenseManager om = mock(OffenseManager.class);
            when(om.doSampleTest()).thenReturn(true);
            AtomicInteger rejected = new AtomicInteger();
            doAnswer(inv -> rejected.incrementAndGet()).when(om).decreaseTrust();
            when(chr.getUser().getOffenseManager()).thenReturn(om);
            AttackInfo[] seen = new AttackInfo[1];
            DamageCalc calc = new DamageCalc(chr, DAMAGE_SEED, DAMAGE_SEED, DAMAGE_SEED) {
                @Override
                public void checkDamage(AttackInfo attackInfo) {
                    seen[0] = attackInfo;
                }
            };
            chr.setDamageCalc(calc);
            Skill own = chr.getSkill(skillId, true);
            if (own != null && slv > 0) {
                own.setCurrentLevel(slv);
            } else if (own != null && own.getCurrentLevel() <= 0) {
                own.setCurrentLevel(own.getMaxLevel());
            }
            field.getChars().add(chr);
            field.getChars().add(observer);
            spawnMobs(field, mobs);
            CastHarness.applyHeld(chr, held, out, n);
            AttackHandler.handleAttack(chr, new InPacket(request), InHeader.valueOf(kind.substring(ATTACK_PREFIX.length())));
            if (seen[0] == null) {
                out.println("ERR\t" + n + "\tno damage check reached (the handler stopped before it)");
            } else {
                report(chr, seen[0], skillId, slv, om, rejected, out, n);
            }
        } catch (Throwable t) {
            out.println("ERR\t" + n + "\t" + t.getClass().getSimpleName() + ": " + t.getMessage() + " @ " + CastHarness.where(t));
        }
        out.println("END\t" + n);
    }

    private static void report(Char chr, AttackInfo ai, int skillId, int slv, OffenseManager om, AtomicInteger rejected,
                               PrintStream out, int n) throws ReflectiveOperationException {
        StringBuilder sb = new StringBuilder();
        Map<BaseStat, Integer> totals = chr.getTotalBasicStats();
        for (BaseStat bs : REPORTED) {
            int v = totals.getOrDefault(bs, 0);
            if (v != 0) {
                sb.append(bs.name()).append('=').append(v).append(' ');
            }
        }
        DamageCalc calc = chr.getDamageCalc();
        double max = (double) call(calc, "getMaxBaseDamage");
        double min = (double) call(calc, "getMinBaseDamage");
        int maxCrit = (int) call(calc, "getMaxCritDamage");
        int minCrit = (int) call(calc, "getMinCritDamage");
        out.println("INFO\t" + n + "\t" + sb + "weapon=" + chr.getWeaponType() + " statRange=" + (long) min + "-" + (long) max
                + " critDamage=" + minCrit + "-" + maxCrit + " skillLevel=" + chr.getSkillLevel(skillId));
        out.println("INFO	" + n + "	layers luk: window stat=" + chr.getStat(Stat.luk) + " passives="
                + chr.getBaseStats().getOrDefault(BaseStat.luk, 0L) + " allStat=" + chr.getBaseStats().getOrDefault(BaseStat.allStat, 0L)
                + " buffs=" + chr.getTemporaryStatManager().getBaseStats().getOrDefault(BaseStat.luk, 0)
                + " equips=" + chr.getEquippedInventory().getBaseStat(BaseStat.luk)
                + " arc=" + chr.getEquippedInventory().getArcBaseStat(BaseStat.luk)
                + " hexa=" + HexaEffects.getStat(chr, BaseStat.luk)
                + " hexaMain=" + HexaEffects.getMainStat(chr, BaseStat.luk)
                + " rate=" + chr.getTotalStat(BaseStat.lukR) + " potentials=" + chr.getPotentialMan().getActivePotentials().size()
                + " job=" + (chr.getJobHandler() == null ? -1 : chr.getJobHandler().getJobBaseStat(BaseStat.luk))
                + " psdWT=" + psd(chr, BaseStat.luk)
                + " levelVar=" + BaseStat.luk.getLevelVar() + " lvPassive=" + chr.getBaseStats().getOrDefault(BaseStat.luk.getLevelVar(), 0L)
                + " lvEquip=" + chr.getEquippedInventory().getBaseStat(BaseStat.luk.getLevelVar())
                + " total=" + chr.getTotalStat(BaseStat.luk));
        double minRatio = max > 0 ? min / max : 1;
        for (MobAttackInfo mai : ai.mobAttackInfo) {
            Mob mob = mai.mob;
            if (mob == null) {
                out.println("MOB\t" + n + "\t" + mai.mobId + "\tnot in the field");
                continue;
            }
            int level = skillId > 0 ? chr.getSkillLevel(skillId) : 0;
            long top = calc.simulateHit(mob, skillId, level > 0 ? level : slv);
            int cr = calc.getSimulatedCritRate(mob, skillId, level > 0 ? level : slv);
            long dot = calc.calcDotDamage(mob, skillId, level > 0 ? level : slv, 0);
            out.println("MOB\t" + n + "\t" + mai.mobId + "\ttemplate=" + mob.getTemplateId() + " level=" + mob.getLevel()
                    + " boss=" + mob.isBoss() + " pdr=" + mob.getForcedMobStat().getPdr() + " crit=" + cr
                     + " dot=" + dot + " top=" + top + " min=" + (long) (top * minRatio) + " hits=" + mai.damages.length);
            for (int j = 0; j < mai.damages.length; j++) {
                long raw = mai.damages[j];
                int before = rejected.get();
                AttackInfo one = new AttackInfo();
                one.skillId = ai.skillId;
                one.slv = ai.slv;
                one.attackHeader = ai.attackHeader;
                MobAttackInfo copy = mai.deepCopy();
                copy.mob = mob;
                copy.damages = new long[]{raw};
                one.mobAttackInfo = new ArrayList<>(List.of(copy));
                new DamageCalc(chr, DAMAGE_SEED, DAMAGE_SEED, DAMAGE_SEED).checkDamage(one);
                boolean flagged = rejected.get() > before;
                out.println("HIT\t" + n + "\t" + mai.mobId + "\t" + j + "\t" + raw + "\t" + (flagged ? "REJECT" : "ok"));
            }
        }
    }

    /** the skills the logged character held, id:level pairs; one that Skill.wz does not have is left out and counted */
    private static void learn(Char chr, String skills, PrintStream out, int n) {
        int missing = 0;
        for (String pair : skills.split(",")) {
            String[] p = pair.split(":");
            Skill skill = SkillData.getSkillDeepCopyById(Integer.parseInt(p[0]));
            if (skill == null) {
                missing++;
                continue;
            }
            skill.setCurrentLevel(Integer.parseInt(p[1]));
            chr.addSkill(skill);
        }
        out.println("INFO	" + n + "	skills learned=" + chr.getSkills().size() + " not in Skill.wz=" + missing);
    }

    private static Object psd(Char chr, BaseStat bs) throws ReflectiveOperationException {
        Method m = Char.class.getDeclaredMethod("getTotalWeaponTypePSDAdditive", BaseStat.class);
        m.setAccessible(true);
        return m.invoke(chr, bs);
    }

    private static void wear(Char chr, String equips, PrintStream out, int n) throws ReflectiveOperationException {
        var assigner = Item.class.getDeclaredField("idAssigner");
        assigner.setAccessible(true);
        assigner.set(null, mock(IdAssigner.class));
        for (String entry : equips.split(";")) {
            if (entry.isBlank()) {
                continue;
            }
            String[] p = entry.split("[|]");
            int slot = Integer.parseInt(p[0]);
            Equip e = ItemData.getEquipDeepCopy(Integer.parseInt(p[1]), false);
            if (e == null) {
                out.println("INFO\t" + n + "\tequip " + p[1] + " has no item data");
                continue;
            }
            e.setiStr((short) 0);
            e.setiDex((short) 0);
            e.setiInt((short) 0);
            e.setiLuk((short) 0);
            e.setiPad((short) 0);
            e.setiMad((short) 0);
            e.setBdr((short) 0);
            e.setImdr((short) 0);
            e.setDamR((short) 0);
            e.setStatR((short) 0);
            List<Integer> options = new ArrayList<>();
            for (int i = 0; i < MAX_OPTIONS; i++) {
                options.add(0);
            }
            if (p.length > 2 && !p[2].isBlank()) {
                for (String kv : p[2].split(",")) {
                    String[] x = kv.split("=");
                    int v = Integer.parseInt(x[1]);
                    switch (x[0]) {
                        case "iStr" -> e.setiStr((short) v);
                        case "iDex" -> e.setiDex((short) v);
                        case "iInt" -> e.setiInt((short) v);
                        case "iLuk" -> e.setiLuk((short) v);
                        case "iPad" -> e.setiPad((short) v);
                        case "iMad" -> e.setiMad((short) v);
                        case "bdr" -> e.setBdr((short) v);
                        case "imdr" -> e.setImdr((short) v);
                        case "damR" -> e.setDamR((short) v);
                        case "statR" -> e.setStatR((short) v);
                        case "chuc" -> e.setChuc((short) v, false);
                        default -> {
                            if (x[0].startsWith("opt")) {
                                options.set(Integer.parseInt(x[0].substring(3)), v);
                            }
                        }
                    }
                }
            }
            e.setOptions(options);
            chr.addItemToInventory(InvType.EQUIP, e, false);
            chr.equip(e, -slot);
        }
    }

    private static void spawnMobs(Field field, String mobs) throws ReflectiveOperationException {
        List<String> pairs = mobs.isBlank() ? List.of(DEFAULT_MOB_OID + ":100100") : List.of(mobs.split(","));
        for (String pair : pairs) {
            String[] p = pair.split(":");
            int template = Integer.parseInt(p[1]);
            CastHarness.cacheNoDrops(template);
            Mob mob = MobData.getMobDeepCopyById(template);
            if (mob != null) {
                mob.setPosition(new Position(MOB_X, 0));
                mob.setField(field);
                mob.setObjectId(Integer.parseInt(p[0]));
                mob.setHp(MOB_HP);
                field.addLife(mob);
            }
        }
    }

    public static void main(String[] args) throws Exception {
        List<String> lines = Files.readAllLines(Path.of(args[0]), StandardCharsets.UTF_8);
        try (PrintStream out = new PrintStream(Files.newOutputStream(Path.of(args[1])), false, StandardCharsets.UTF_8)) {
            int n = 0;
            for (String line : lines) {
                if (line.isBlank() || line.startsWith("#")) {
                    continue;
                }
                run(n++, line.split("\t", -1), out);
                out.flush();
            }
        }
        System.exit(0);
    }
}
