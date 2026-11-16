package net.swordie.ms.world.field.modules;

import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.constants.GameConstants;
import net.swordie.ms.enums.EliteState;
import net.swordie.ms.enums.WeatherEffNoticeType;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.loaders.DataTable;
import net.swordie.ms.loaders.MobData;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.util.Util;
import net.swordie.ms.util.container.Tuple;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.world.field.fieldevents.timedfieldevents.elitechampions.*;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Supplier;

/**
 * Created on 08/02/2022.
 *
 * @author Asura
 */
public class EliteFieldModule {
    private static final Logger log = LogManager.getLogger();
    /** Elite grades 0-2 (Etc.wz EliteMobSkill.img), each with its own skills */
    private static final int ELITE_GRADES = 3;

    private static void startRandomEliteChampion(Field field) {
        var rList = new ArrayList<EliteChampionFieldEvent>() {{
            add(new BlackCrescendoSlimeEvent(field, GameConstants.ELITE_CHAMPION_TIME_LIMIT));
            add(new DarkGeminiGargoyleEvent(field, GameConstants.ELITE_CHAMPION_TIME_LIMIT));
            add(new DarkWolfEvent(field, GameConstants.ELITE_CHAMPION_TIME_LIMIT));
            add(new IllusionFlowerEvent(field, GameConstants.ELITE_CHAMPION_TIME_LIMIT));
            add(new ShadowButterflyEvent(field, GameConstants.ELITE_CHAMPION_TIME_LIMIT));
        }};

        var fieldEvent = Util.getRandomFromCollection(rList);
        fieldEvent.setup();
    }

    public static void spawnEliteVersion(Field field, Mob mob) {
        Mob elite = eliteVersion(field, mob);
        if (elite == null) {
            return;
        }
        field.setNextEliteSpawnTime(System.currentTimeMillis() + GameConstants.ELITE_MOB_RESPAWN_TIME * 1000);
        field.spawnLife(elite, null);
        field.broadcastPacket(WvsContext.weatherEffectNotice(WeatherEffNoticeType.EliteBoss,
                "A powerful enemy enveloped by a sinister energy emerges.", GameConstants.ELITE_NOTICE_MS));
    }

    record Multipliers(int minLevel, double hp, double exp, double attack) {
    }

    private static final Supplier<List<Multipliers>> MULTIPLIERS = DataTable.cached("elite-monsters", t -> {
        List<Multipliers> rows = new ArrayList<>();
        for (DataTable.Row r : t.rows()) {
            rows.add(new Multipliers(r.i("min_level"), r.d("hp"), r.d("exp"), r.d("attack")));
        }
        rows.sort(Comparator.comparingInt(Multipliers::minLevel));
        return List.copyOf(rows);
    });

    /** The multipliers of the band the level is in (resources/data/elite-monsters.tsv). */
    static Multipliers multipliers(int level) {
        Multipliers band = MULTIPLIERS.get().get(0);
        for (Multipliers m : MULTIPLIERS.get()) {
            if (m.minLevel() <= level) {
                band = m;
            }
        }
        return band;
    }

    /**
     * The elite of a monster where it stands, not yet spawned (null when the grade has no elite skills): the monster's
     * own stats (with what its field gave it, such as a buffed channel or a scaled level) times its level band's.
     */
    public static Mob eliteVersion(Field field, Mob mob) {
        Mob elite = MobData.getMobDeepCopyById(mob.getTemplateId());
        elite.setForcedMobStat(mob.getForcedMobStat().deepCopy());
        elite.setHomePosition(mob.getPosition().deepCopy());
        elite.setPosition(mob.getPosition().deepCopy());
        elite.setCurFoodhold(mob.getCurFoodhold().deepCopy());
        elite.setHomeFoothold(mob.getCurFoodhold().deepCopy());
        elite.setNotRespawnable(true);
        int eliteGrade = ThreadLocalRandom.current().nextInt(ELITE_GRADES);
        elite.setEliteType(1);
        elite.setEliteGrade(eliteGrade);
        elite.setScale(GameConstants.ELITE_MOB_SCALE);
        List<Tuple<Integer, Integer>> possibleSkills = SkillData.getEliteMobSkillsByGrade(eliteGrade);
        if (possibleSkills == null || possibleSkills.isEmpty()) {
            log.error("No EliteMobSkill.img rows for elite grade {}: no elite spawned for mob {}", eliteGrade,
                    mob.getTemplateId());
            return null;
        }
        Tuple<Integer, Integer> skill = Util.getRandomFromCollection(possibleSkills);
        elite.addEliteSkill(skill.getLeft(), skill.getRight());
        strengthen(elite);
        return elite;
    }

    /** An elite's HP, EXP and attack: its monster's times its level band's multipliers. */
    public static void strengthen(Mob elite) {
        Multipliers m = multipliers(elite.getForcedMobStat().getLevel());
        long hp = (long) (m.hp() * elite.getMaxHp());
        elite.setMaxHp(hp);
        elite.setHp(hp);
        elite.getForcedMobStat().setExp((long) (m.exp() * elite.getForcedMobStat().getExp()));
        elite.setPad((int) (elite.getPad() * m.attack()));
        elite.setMad((int) (elite.getMad() * m.attack()));
    }

    private static void spawnEliteBoss(Field field, Mob deathMob) {
        int bossTemplate = Util.getRandomFromCollection(GameConstants.ELITE_BOSS_TEMPLATES);
        // At Halloween an Elite Pumpkin Zombie sometimes comes instead
        bossTemplate = net.swordie.ms.world.SeasonalEvents.pickEliteBoss(bossTemplate);
        Mob eliteMob = MobData.getMobDeepCopyById(bossTemplate);
        eliteMob.setEliteType(3);
        eliteMob.setNotRespawnable(true);
        eliteMob.setMaxHp(net.swordie.ms.world.SeasonalEvents.eliteBossBaseHp(bossTemplate,
                MobData.getMobDeepCopyById(eliteMob.getTemplateId()).getMaxHp()) * GameConstants.ELITE_BOSS_HP_RATE);
        eliteMob.setHp(eliteMob.getMaxHp());
        eliteMob.setHomeFoothold(deathMob.getHomeFoothold().deepCopy());
        eliteMob.setCurFoodhold(deathMob.getCurFoodhold().deepCopy());
        eliteMob.setPosition(deathMob.getPosition().deepCopy());
        eliteMob.setHomePosition(deathMob.getPosition().deepCopy());
        field.spawnLife(eliteMob, null);
        field.setEliteState(EliteState.EliteBoss);
        field.broadcastPacket(FieldPacket.eliteState(EliteState.EliteBoss, false, GameConstants.ELITE_BOSS_BGM,
                null, null, true));
    }

    public static void checkSpawnElite(Field field, Mob mob) {
        if (field.canSpawnElite() && mob.getEliteType() == 0 && !mob.isNotRespawnable() &&
                Util.succeedProp(GameConstants.ELITE_MOB_SPAWN_CHANCE, 1000)) {
            var eliteKillCount = field.getKilledElites();
            if (eliteKillCount > 1 && eliteKillCount % GameConstants.ELITE_CHAMPION_CYCLIC_COUNT == 0) {
                field.incrementEliteKillCount();
                field.setNextEliteSpawnTime(System.currentTimeMillis() + GameConstants.ELITE_MOB_RESPAWN_TIME * 1000);
                startRandomEliteChampion(field);
            } else {
                spawnEliteVersion(field, mob);
            }

        } else if (mob.getEliteType() == 1) {
            field.incrementEliteKillCount();
            String msg = null;
            if (field.getKilledElites() >= GameConstants.ELITE_BOSS_REQUIRED_KILLS) {
                field.setKilledElites(field.getKilledElites() % GameConstants.ELITE_BOSS_REQUIRED_KILLS);
                spawnEliteBoss(field, mob);

            } else if (field.getKilledElites() >= GameConstants.ELITE_MOB_DARK_NOTIFICATION) {
                msg = "You feel something in the dark energy...";
            } else {
                msg = "The dark energy is still here. It's making the place quite grim.";
            }
            mob.getField().broadcastPacket(WvsContext.weatherEffectNotice(WeatherEffNoticeType.EliteBoss, msg, GameConstants.ELITE_NOTICE_MS));

        } else if (mob.getEliteType() == EliteState.BonusStage.getVal()) {
            field.broadcastPacket(FieldPacket.eliteState(EliteState.None, true, null, null, null, true));
            field.setEliteState(EliteState.None);
        }
    }
}
