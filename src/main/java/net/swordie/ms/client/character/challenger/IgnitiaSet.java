package net.swordie.ms.client.character.challenger;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.items.ItemOption;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.ms.enums.BaseStat;
import net.swordie.ms.loaders.ItemData;

import java.util.Map;

/**
 * The Challenger Key (item 2340001) adds one Ignitia set tier to the character, up to 8. The tiers come from
 * Item.wz/Consume/0234.img.xml 02340001 info/setEffect: every tier adds 40 Attack/Magic ATT and one option line
 * (60024/60087/60088 at level 13), plus the tier's flat stats.
 *
 * <p>The count is kept in quest-ex record {@link #RECORD}, so it survives restarts without a schema change. The
 * stats are added to the base stat cache in {@link Char#initBaseStats()}.
 */
public final class IgnitiaSet {

    public static final int KEY_ITEM = 2340001;
    static final int RECORD = 12301;
    static final String COUNT_KEY = "count";
    static final int MAX_TIER = 8;

    private static final int TIER_HP_MP = 2500;
    private static final int TIER_PDD = 600;
    private static final int OPTION_FIRST = 60024;
    private static final int OPTION_SECOND = 60087;
    private static final int OPTION_THIRD = 60088;

    /** pad, mad, mhp, mmp, allStat, pdd, mhpR, mmpR, option id (0 = none), option level */
    private static final int[][] TIERS = {
            {40, 40, TIER_HP_MP, TIER_HP_MP, 0, 0, 0, 0, OPTION_FIRST, 13},
            {40, 40, 0, 0, 50, TIER_PDD, 0, 0, OPTION_FIRST, 13},
            {40, 40, 0, 0, 0, 0, 15, 15, OPTION_FIRST, 13},
            {40, 40, 0, 0, 0, 0, 0, 0, OPTION_SECOND, 13},
            {40, 40, 0, 0, 0, 0, 0, 0, OPTION_THIRD, 13},
            {40, 40, TIER_HP_MP, TIER_HP_MP, 50, 0, 0, 0, OPTION_THIRD, 13},
            {40, 40, 0, 0, 0, 0, 0, 0, OPTION_THIRD, 13},
            {40, 40, 0, 0, 0, 0, 0, 0, OPTION_THIRD, 13},
    };

    private IgnitiaSet() {
    }

    /** @return how many keys the character has applied, 0..8 */
    public static int count(Char chr) {
        QuestManager qm = chr.getQuestManager();
        if (qm == null) {
            return 0;
        }
        Quest quest = qm.getQuestById(RECORD);
        String value = quest == null ? null : quest.getProperty(COUNT_KEY);
        try {
            return value == null || value.isEmpty() ? 0 : Math.min(MAX_TIER, Math.max(0, Integer.parseInt(value)));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /** Uses one Challenger Key: raises the set tier by one, up to 8. */
    public static void use(Char chr, Item item) {
        int count = count(chr);
        if (count >= MAX_TIER) {
            chr.chatMessage("The Ignitia set is already at its 8-set maximum.");
            chr.dispose();
            return;
        }
        setCount(chr, count + 1);
        chr.consumeItem(item, 1);
        chr.initBaseStats();
        chr.chatMessage(String.format("Ignitia Set: %d-set effect applied.", count + 1));
        chr.dispose();
    }

    private static void setCount(Char chr, int count) {
        QuestManager qm = chr.getQuestManager();
        if (qm == null) {
            return;
        }
        Quest quest = qm.getQuestById(RECORD);
        if (quest == null) {
            quest = qm.newExRecord(RECORD);
        }
        quest.setProperty(COUNT_KEY, String.valueOf(count));
        chr.write(WvsContext.message(MessagePacket.questRecordMessage(quest)));
        chr.write(WvsContext.message(MessagePacket.questRecordExMessage(quest)));
    }

    /** Adds the reached tiers to the character's base stats; called at the end of {@link Char#initBaseStats()}. */
    public static void apply(Char chr) {
        int count = count(chr);
        if (count <= 0 || chr.getBaseStats() == null) {
            return;
        }
        Map<BaseStat, Long> stats = chr.getBaseStats();
        for (int i = 0; i < count; i++) {
            int[] tier = TIERS[i];
            add(stats, BaseStat.pad, tier[0]);
            add(stats, BaseStat.mad, tier[1]);
            add(stats, BaseStat.mhp, tier[2]);
            add(stats, BaseStat.mmp, tier[3]);
            add(stats, BaseStat.str, tier[4]);
            add(stats, BaseStat.dex, tier[4]);
            add(stats, BaseStat.inte, tier[4]);
            add(stats, BaseStat.luk, tier[4]);
            add(stats, BaseStat.pdd, tier[5]);
            add(stats, BaseStat.mhpR, tier[6]);
            add(stats, BaseStat.mmpR, tier[7]);
            if (tier[8] != 0) {
                ItemOption option = ItemData.getItemOptionById(tier[8]);
                if (option != null) {
                    for (var e : option.getStatValuesByLevel(tier[9]).entrySet()) {
                        add(stats, e.getKey(), (long) (double) e.getValue());
                    }
                }
            }
        }
    }

    private static void add(Map<BaseStat, Long> stats, BaseStat stat, long value) {
        if (value != 0) {
            stats.merge(stat, value, Long::sum);
        }
    }
}
