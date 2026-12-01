package net.swordie.ms.client.character;

import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.constants.GameConstants;
import net.swordie.ms.constants.JobConstants;
import net.swordie.ms.constants.SkillConstants;
import net.swordie.ms.enums.HarvestResultType;
import net.swordie.ms.enums.Stat;
import net.swordie.ms.handlers.executors.EventManager;
import net.swordie.ms.life.Reactor;
import net.swordie.ms.life.drop.DropInfo;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.loaders.FieldData;
import net.swordie.ms.loaders.ReactorData;
import net.swordie.ms.util.Position;
import net.swordie.ms.util.ResetClock;
import net.swordie.ms.util.Util;
import net.swordie.ms.world.field.Field;

import java.util.HashSet;
import java.util.concurrent.TimeUnit;

/**
 * The manual Ardentmill profession and harvesting flow, after the v249 (Minar Picnic) profession changes: max Fatigue
 * 500 (600 on Heroic worlds) with no hourly recovery, no crafting cooldowns, and the Harvesting Farms as solo fields
 * that open once the character has defeated 1,000 monsters near their level, leaving when Fatigue runs out.
 * <p>
 * Stopgaps (not in the client data or the patch notes; GMS places the farm nodes server side): the 16 farm nodes in a
 * row, their 30 s respawn, 1 Fatigue per gather, the gather success chance and mastery gain. The kill count is daily,
 * as the notes say for the Mysterious nodes; for the farms they don't say. The 1-5 materials and the 5% Rose Clipping
 * are the server's earlier gather values.
 */
public final class Professions {
    public static final int ARDENTMILL = 910001000;
    public static final int HERB_LECTURE = 910001001;
    public static final int MINING_LECTURE = 910001002;
    public static final int INTRO_QUEST = 3194;
    public static final int FARM_KILL_REQUIREMENT = 1000;
    public static final int GATHER_FATIGUE = 1;

    private static final int DAILY_RECORD = 89999949;
    private static final int FIRST_FARM = 910001100;
    private static final int FARM_INTERVAL = 50;
    private static final int FARM_COUNT = 4;
    private static final int FARM_NODE_RESPAWN_SECONDS = 30;
    private static final int ZERO_TEMPLE = 320000000;
    private static final int ZERO_CHAPTER_FOUR_END = 40409;

    private Professions() {
    }

    public static boolean canTrain(Char chr) {
        if (chr.getLevel() < 100) {
            return false;
        }
        if (JobConstants.isZero(chr.getJob())) {
            return chr.getQuestManager().hasQuestCompleted(ZERO_CHAPTER_FOUR_END);
        }
        return JobConstants.getAdvancementTier(chr.getJob()) >= 2
                && chr.getQuestManager().hasQuestCompleted(INTRO_QUEST);
    }

    public static int maxLevel(int skill) {
        return switch (skill) {
            case SkillConstants.HERBALISM_SKILL, SkillConstants.MINING_SKILL -> SkillConstants.MAKING_SKILL_EXPERT_LEVEL;
            case SkillConstants.SMITHING_CRAFT_SKILL, SkillConstants.ACCESSORY_CRAFT_SKILL,
                    SkillConstants.ALCHEMY_CRAFT_SKILL -> SkillConstants.MAKING_SKILL_MEISTER_LEVEL;
            default -> 0;
        };
    }

    public static boolean isProfessionSkill(int skill) {
        return maxLevel(skill) > 0;
    }

    public static boolean learn(Char chr, int skill) {
        int map = chr.getFieldID();
        boolean atTrainer = map == ARDENTMILL || map == ZERO_TEMPLE && JobConstants.isZero(chr.getJob());
        if (!atTrainer || !canTrain(chr) || !isProfessionSkill(skill) || chr.getMakingSkillLevel(skill) > 0) {
            return false;
        }
        int required = switch (skill) {
            case SkillConstants.SMITHING_CRAFT_SKILL, SkillConstants.ACCESSORY_CRAFT_SKILL -> SkillConstants.MINING_SKILL;
            case SkillConstants.ALCHEMY_CRAFT_SKILL -> SkillConstants.HERBALISM_SKILL;
            default -> 0;
        };
        if (required != 0 && chr.getMakingSkillLevel(required) <= 0) {
            chr.chatMessage("Learn " + SkillConstants.getMakingSkillName(required) + " first.");
            return false;
        }
        // GMS 272.3 (capture professions_02): level 1 (1 << 24), master level 10 for Herbalism and Mining, 13 for
        // Smithing and Alchemy (Accessory Crafting assumed the same)
        chr.addSkill(skill, 1 << 24, skill == SkillConstants.HERBALISM_SKILL || skill == SkillConstants.MINING_SKILL
                ? maxLevel(skill) : 13);
        return chr.getMakingSkillLevel(skill) == 1;
    }

    /**
     * The effect GMS 272.3 shows when a profession is learned (capture professions_02): SET_MAKING_MEISTER_SKILL_EFF
     * (character id, int 0), then the avatar effect (equip_product_levelup, or alchemy_levelup for Alchemy) with int -1.
     */
    public static void learnedEffect(Char chr, String effectPath) {
        var meister = new net.swordie.ms.connection.OutPacket(net.swordie.ms.handlers.header.OutHeader.SET_MAKING_MEISTER_SKILL_EFF);
        meister.encodeInt(chr.getId());
        meister.encodeInt(0);
        chr.write(meister);
        chr.write(net.swordie.ms.connection.packet.UserPacket.effect(
                net.swordie.ms.connection.packet.Effect.avatarOrientedWithTail(effectPath, -1)));
    }

    public static boolean canCraftHere(Char chr) {
        return chr.getFieldID() == ARDENTMILL
                || (chr.getFieldID() >= HERB_LECTURE && chr.getFieldID() <= MINING_LECTURE)
                || (chr.getFieldID() == ZERO_TEMPLE && JobConstants.isZero(chr.getJob()));
    }

    private static Quest dailyRecord(Char chr) {
        var qm = chr.getQuestManager();
        Quest record = qm.getQuestById(DAILY_RECORD);
        if (record == null) {
            qm.setHiddenRecord(DAILY_RECORD, "");
            record = qm.getQuestById(DAILY_RECORD);
        }
        String today = ResetClock.today().toString();
        if (!today.equals(record.getProperty("day"))) {
            record.setProperty("day", today);
            record.setProperty("kills", 0);
            if (chr.getStat(Stat.fatigue) != 0) {
                chr.setStatAndSendPacket(Stat.fatigue, 0);
            }
        }
        return record;
    }

    public static void resetFatigueIfNeeded(Char chr) {
        dailyRecord(chr);
    }

    public static boolean hasFatigueRoom(Char chr, int cost) {
        resetFatigueIfNeeded(chr);
        int limit = chr.getWorld() != null && chr.getWorld().isReboot() ? 600 : 500;
        int fatigue = chr.getStat(Stat.fatigue);
        return fatigue < limit && cost >= 0 && cost <= limit - fatigue;
    }

    public static void spendFatigue(Char chr, int amount) {
        if (amount > 0) {
            chr.setStatAndSendPacket(Stat.fatigue, chr.getStat(Stat.fatigue) + amount);
        }
    }

    public static void rememberReturnField(Char chr) {
        int field = chr.getFieldID();
        if (field > 0 && field != ARDENTMILL && !isFarm(field)) {
            dailyRecord(chr).setProperty("returnField", field);
        }
    }

    public static int returnField(Char chr) {
        int field = dailyRecord(chr).getIntProperty("returnField");
        return field > 0 && field != ARDENTMILL && FieldData.getFieldInfoById(field) != null ? field : 100000000;
    }

    public static int farmKills(Char chr) {
        return dailyRecord(chr).getIntProperty("kills");
    }

    public static void onMobKill(Char chr, Mob mob) {
        if (chr.getLevel() < 100 || chr != mob.getMostDamageChar() || mob.isBoss() || !mob.isDead()
                || Math.abs(mob.getLevel() - chr.getLevel()) >= GameConstants.MOBS_NEAR_YOUR_LEVEL_RANGE) {
            return;
        }
        var record = dailyRecord(chr);
        int kills = record.getIntProperty("kills");
        if (kills < FARM_KILL_REQUIREMENT) {
            record.setProperty("kills", kills + 1);
        }
    }

    public static int farmMap(int tier) {
        return tier >= 0 && tier < FARM_COUNT ? FIRST_FARM + FARM_INTERVAL * tier : 0;
    }

    public static boolean isFarm(int fieldId) {
        int offset = fieldId - FIRST_FARM;
        return offset >= 0 && offset < FARM_COUNT * FARM_INTERVAL && offset % FARM_INTERVAL == 0;
    }

    public static void populateFarm(Field field) {
        if (!isFarm(field.getId()) || field.getInstance() == null || !field.getReactors().isEmpty()) {
            return;
        }
        int tier = (field.getId() - FIRST_FARM) / FARM_INTERVAL;
        int firstNode = tier * 2;
        int variants = tier == FARM_COUNT - 1 ? 4 : 2;
        for (int i = 0; i < 16; i++) {
            int template = (i % 2 == 0 ? GameConstants.HARVEST_HERB_START : GameConstants.HARVEST_VEIN_START)
                    + firstNode + i / 2 % variants;
            spawnNode(field, template, new Position(360 + i * 125, 508));
        }
    }

    private static void spawnNode(Field field, int template, Position position) {
        var reactor = ReactorData.getReactorByID(template);
        var foothold = field.findFootHoldBelow(position);
        if (foothold != null) {
            reactor.setFh(foothold.getId());
            reactor.setPosition(position);
            field.spawnLife(reactor, null);
        }
    }

    public static void respawnFarmNode(Field field, Reactor reactor) {
        if (!isFarm(field.getId()) || field.getInstance() == null) {
            return;
        }
        int template = reactor.getTemplateId();
        Position position = reactor.getPosition().deepCopy();
        EventManager.addEvent(() -> {
            if (!field.getChars().isEmpty()) {
                spawnNode(field, template, position);
            }
        }, FARM_NODE_RESPAWN_SECONDS, TimeUnit.SECONDS);
    }

    public static HarvestResultType checkGather(Char chr, Reactor reactor) {
        if (chr.getField() != reactor.getField() || chr.getPosition() == null
                || Math.abs(chr.getPosition().getX() - reactor.getPosition().getX()) > 150
                || Math.abs(chr.getPosition().getY() - reactor.getPosition().getY()) > 100) {
            return HarvestResultType.TooFarAway;
        }
        boolean herb = reactor.getTemplateId() < GameConstants.HARVEST_VEIN_START;
        int skill = herb ? SkillConstants.HERBALISM_SKILL : SkillConstants.MINING_SKILL;
        if (chr.getMakingSkillLevel(skill) <= 0) {
            return herb ? HarvestResultType.HerbalismNoSkill : HarvestResultType.MiningNoSkill;
        }
        return hasFatigueRoom(chr, GATHER_FATIGUE) ? HarvestResultType.Success : HarvestResultType.NotEnoughFatigue;
    }

    public static boolean gather(Char chr, Reactor reactor) {
        Field field = chr.getField();
        if (field == null) {
            return false;
        }
        synchronized (reactor) {
            if (field.getLifeByObjectID(reactor.getObjectId()) != reactor
                    || checkGather(chr, reactor) != HarvestResultType.Success) {
                return false;
            }
            int id = reactor.getTemplateId();
            boolean herb = id < GameConstants.HARVEST_VEIN_START;
            int skill = herb ? SkillConstants.HERBALISM_SKILL : SkillConstants.MINING_SKILL;
            int node = id % 100;
            int level = node == 10 ? 1 : Math.min(node + 1, 10);
            boolean success = Util.succeedProp(100 - Math.max(0, level - chr.getMakingSkillLevel(skill)) * 10);
            spendFatigue(chr, GATHER_FATIGUE);
            chr.addMakingSkillProficiency(skill, success ? 20 : 2);
            chr.addTraitExp(SkillConstants.getIncStatByMakingSkill(skill), GameConstants.getTraitExpByMakingSkillLevel(level));
            chr.write(FieldPacket.gatherResult(chr, success));

            if (success) {
                var drops = new HashSet<DropInfo>();
                for (int material : GameConstants.getGatherDrops(id)) {
                    int quantity = Util.getRandom(1, 5);
                    var drop = new DropInfo(material, 10000);
                    drop.setMinQuant(quantity);
                    drop.setMaxQuant(quantity);
                    drops.add(drop);
                }
                if (Util.succeedProp(5)) {
                    drops.add(new DropInfo(4032933, 10000)); // Rose Clipping
                }
                field.drop(drops, reactor.getPosition(), chr.getId());
            }
            field.removeLife(reactor.getObjectId(), false);
            respawnFarmNode(field, reactor);
            return true;
        }
    }
}
