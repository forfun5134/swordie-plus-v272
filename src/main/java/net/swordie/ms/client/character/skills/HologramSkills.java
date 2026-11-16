package net.swordie.ms.client.character.skills;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.items.Equip;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.skills.info.AttackInfo;
import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.loaders.DataTable;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.util.Position;
import net.swordie.ms.util.Util;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

/**
 * Quanah's Hologram skills as GMS v272 runs them: the skill options of the worn equips give the levels; a direct skill
 * attack that lands activates each base skill that is off its cooldown at its dummyStr% (one REGISTER_EXTRA_SKILL of
 * 80013218 for all of them), a base skill's own attack its enhanced skill the same way, and the client then attacks
 * with them. No MP, no cooldown packet.
 */
public class HologramSkills {

    private static final Logger log = LogManager.getLogger();

    public static final int ACTIVATION_SKILL = 80013218;
    public static final int BLACK_HOLE = 80013205;
    public static final int MISSION_QUEST = 69168;
    private static final String MISSION_KEY = "Hologram";
    /** String.wz Skill: "Can be stacked up to Lv. 3 as an equipment skill" (a prismatic jewel for more). */
    private static final int MAX_EQUIP_LEVEL = 3;
    /** Skill.wz 80013218 extraSkillInfo: the five base skills, then their enhanced ones, then the projections'. */
    public static final int JOBS = 5;
    private static final int PROJECTION_LEVEL = 1;
    private static final Set<OutHeader> DIRECT_ATTACKS = Set.of(OutHeader.REMOTE_MELEE_ATTACK,
            OutHeader.REMOTE_SHOOT_ATTACK, OutHeader.REMOTE_MAGIC_ATTACK, OutHeader.REMOTE_BODY_ATTACK);

    private record Row(int option, int skill, int attack, int program) {
    }

    private static final Supplier<List<Row>> ROWS = DataTable.cached("hologram-skills", t -> t.rows().stream()
            .map(r -> new Row(r.i("option"), r.i("skill"), r.i("attack"), r.i("program"))).toList());

    private static volatile List<Integer> extraSkills;

    private final Char chr;
    private final Map<Integer, Long> readyAt = new HashMap<>();
    private final Set<Integer> activated = new HashSet<>();

    public HologramSkills(Char chr) {
        this.chr = chr;
    }

    /** The equipment skills the equips' skill options give, each at most {@link #MAX_EQUIP_LEVEL}. */
    public static Map<Integer, Integer> levels(Collection<Item> worn) {
        Map<Integer, Integer> skillOf = new HashMap<>();
        for (Row row : ROWS.get()) {
            if (row.option() > 0) {
                skillOf.put(row.option(), row.skill());
            }
        }
        Map<Integer, Integer> levels = new HashMap<>();
        for (Item item : worn) {
            if (item instanceof Equip equip) {
                for (int option : equip.getJewelOptions().getSkillOptions()) {
                    Integer skill = skillOf.get(option);
                    if (skill != null) {
                        levels.merge(skill, 1, Integer::sum);
                    }
                }
            }
        }
        levels.replaceAll((skill, level) -> Math.min(level, MAX_EQUIP_LEVEL));
        return levels;
    }

    /** The Hologram skill an attack with this id is (Bolt Barrage's hits, 80013198, are 80013197), or 0. */
    public static int skillOfAttack(int attackSkill) {
        for (Row row : ROWS.get()) {
            if (row.attack() == attackSkill && activationOrder().contains(row.skill())) {
                return row.skill();
            }
        }
        return 0;
    }

    /** 80013218's extraSkillInfo: the base and enhanced Hologram skills, then the projections' (the client's data index). */
    public static List<Integer> activationOrder() {
        List<Integer> known = extraSkills;
        if (known != null) {
            return known;
        }
        SkillInfo si = SkillData.getSkillInfoById(ACTIVATION_SKILL);
        List<Integer> all = new ArrayList<>();
        if (si != null) {
            si.getExtraSkillInfo().forEach(entry -> all.addAll(entry.keySet()));
        }
        if (all.size() < JOBS * 2) {
            return List.of();
        }
        extraSkills = List.copyOf(all);
        return extraSkills;
    }

    /** The level of a base skill, or of the base skill an enhanced one belongs to, from the worn equips. */
    public int levelOf(int skillId) {
        List<Integer> order = activationOrder();
        int index = order.indexOf(skillId);
        int base = index >= JOBS && index < JOBS * 2 ? order.get(index - JOBS) : skillId;
        return levels(chr.getEquippedInventory().getItems()).getOrDefault(base, 0);
    }

    /** The projection a Battlesim Simulation Program sends, or 0. */
    public static int projectionOf(int programSkill) {
        for (Row row : ROWS.get()) {
            if (row.program() == programSkill) {
                return row.skill();
            }
        }
        return 0;
    }

    /** A base or enhanced Hologram skill's hit (not a projection's). */
    public static boolean isOwnHit(int attackSkill) {
        int index = activationOrder().indexOf(skillOfAttack(attackSkill));
        return index >= 0 && index < JOBS * 2;
    }

    /**
     * An attack request with a Hologram skill: taken without MP or cooldown when the worn equips give the skill, a
     * projection's while it is within the cooldown its activation started.
     */
    public boolean acceptsAttack(int attackSkill) {
        int skill = skillOfAttack(attackSkill);
        if (skill == 0) {
            return false;
        }
        if (activationOrder().indexOf(skill) >= JOBS * 2) {
            return readyAt.getOrDefault(skill, 0L) > Util.getCurrentTimeLong();
        }
        return levelOf(skill) > 0;
    }

    /**
     * A Simulation Program's projection after a Hologram hit (GL_QuanahDungeon codes 16-20): the projection's skill
     * off its Skill.wz cooldown, at its dummyStr% where it has one (Bolt Barrage's 35), else always.
     */
    public void project(int projection) {
        List<Integer> order = activationOrder();
        int index = order.indexOf(projection);
        SkillInfo si = SkillData.getSkillInfoById(projection);
        long now = Util.getCurrentTimeLong();
        if (index < JOBS * 2 || si == null || readyAt.getOrDefault(projection, 0L) > now) {
            return;
        }
        int chance = si.getValue(SkillStat.dummyStr, PROJECTION_LEVEL);
        if (chance > 0 && !Util.succeedProp(chance)) {
            return;
        }
        readyAt.put(projection, now + si.getValue(SkillStat.cooltime, PROJECTION_LEVEL) * 1000L);
        chr.write(FieldPacket.registerExtraSkill(ACTIVATION_SKILL,
                List.of(activation(projection, chr.getPosition(), chr.isLeft(), index))));
    }

    public void onAttack(AttackInfo attackInfo) {
        if (attackInfo.summon != null || attackInfo.attackHeader == null || !DIRECT_ATTACKS.contains(attackInfo.attackHeader) || !landed(attackInfo)) {
            return;
        }
        List<Integer> order = activationOrder();
        if (order.isEmpty()) {
            log.error("Skill {} has no extraSkillInfo for the Hologram skills", ACTIVATION_SKILL);
            return;
        }
        int hologram = skillOfAttack(attackInfo.skillId);
        if (hologram != 0) {
            if (activated.remove(hologram)) {
                countMission();
            }
            int index = order.indexOf(hologram);
            if (index >= 0 && index < JOBS) {
                activate(List.of(order.get(index + JOBS)), order);
            }
        } else if (attackInfo.skillId > 0 && attackInfo.skillId != BLACK_HOLE) {
            activate(order.subList(0, JOBS), order);
        }
    }

    private static boolean landed(AttackInfo attackInfo) {
        return attackInfo.mobAttackInfo.stream().anyMatch(mai -> mai.mob != null && mai.totalDamage > 0);
    }

    private void activate(List<Integer> skills, List<Integer> order) {
        long now = Util.getCurrentTimeLong();
        List<ExtraSkillInfo> entries = new ArrayList<>();
        for (int skill : skills) {
            int slv = levelOf(skill);
            SkillInfo si = slv > 0 ? SkillData.getSkillInfoById(skill) : null;
            if (si == null || readyAt.getOrDefault(skill, 0L) > now
                    || !Util.succeedProp(si.getValue(SkillStat.dummyStr, slv))) {
                continue;
            }
            readyAt.put(skill, now + si.getValue(SkillStat.cooltime, slv) * 1000L);
            activated.add(skill);
            entries.add(activation(skill, chr.getPosition(), chr.isLeft(), order.indexOf(skill)));
        }
        if (!entries.isEmpty()) {
            chr.write(FieldPacket.registerExtraSkill(ACTIVATION_SKILL, entries));
        }
    }

    /** One activation as GMS sends it: no delay, 1, the skill's place in 80013218's extraSkillInfo. */
    public static ExtraSkillInfo activation(int skill, Position position, boolean left, int dataIndex) {
        return new ExtraSkillInfo(skill, position, left, 0, 1).withDataIndex(dataIndex);
    }

    /** Quest 69168 counts each activation the client attacks with. */
    private void countMission() {
        if (!chr.getQuestManager().hasQuestInProgress(MISSION_QUEST)) {
            return;
        }
        Quest quest = chr.getQuestManager().getQuestById(MISSION_QUEST);
        quest.convertQRValueToProperties();
        String count = quest.getProperty(MISSION_KEY);
        int done = count != null && count.matches("[0-9]{1,9}") ? Integer.parseInt(count) : 0;
        quest.setProperty(MISSION_KEY, done + 1);
        chr.write(WvsContext.message(MessagePacket.questRecordExMessage(quest)));
    }
}
