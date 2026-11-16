package net.swordie.ms.connection.packet;

import net.swordie.ms.client.character.emoticons.EmoticonType;
import net.swordie.ms.client.character.items.Equip;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.enums.CharSlotIncResult;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.enums.MonsterCollectionResultType;
import net.swordie.ms.enums.TrunkSlotIncResult;
import net.swordie.ms.enums.WeatherEffNoticeType;
import net.swordie.ms.util.FileTime;
import org.junit.Test;

import net.swordie.ms.util.container.Tuple;
import java.util.Collections;
import java.util.List;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

/** WvsContext writers that carry sub-type numbers or fixed fields, pinned before their names were cleaned up. */
public class WvsContextGoldenTest {

    @Test
    public void eventNameTag() {
        // GMS v272 new-character login: five (empty string, tag) pairs, tag -1 when none is selected
        assertBytes("8501" + "000003" + "0000FF".repeat(4), WvsContext.updateEventNameTag(new int[]{3}));
    }

    @Test
    public void equipTabGrown() {
        assertBytes("A1000138", WvsContext.inventoryGrow(InvType.EQUIP, 56));
    }

    @Test
    public void storageRoomExpanded() {
        assertBytes("A50101000000" + "01" + "04000000", WvsContext.trunkSlotIncResult(TrunkSlotIncResult.EXPANDED, 4));
    }

    /** Coupon Slot Expansions.txt 10:12:04.869: 2350003 used, the slot added with the client's message. */
    @Test
    public void characterSlotAdded() {
        assertBytes("CA00" + "01000000" + "00000000", WvsContext.charSlotIncResult(CharSlotIncResult.EXPANDED));
    }

    @Test
    public void guildAttendMapInfo() {
        assertBytes("2A0B000000000000000001000000", WvsContext.guildAttendMapInfo());
    }

    @Test
    public void monsterBookSetCard() {
        assertBytes("010101E150240001000000", WvsContext.monsterBookSetCard(2380001));
        assertBytes("010100", WvsContext.monsterBookSetCard(0));
    }

    @Test
    public void blackFlameWindows() {
        assertBytes("640100000000", WvsContext.flameApplied());
        assertBytes("640102000000", WvsContext.memorialFlameClear());
    }

    @Test
    public void randomMission() {
        assertBytes("DA0100000000", WvsContext.randomMissionClose());
    }

    @Test
    public void weatherNotice() {
        assertBytes("1401050068656C6C6F07000000B80B000001", WvsContext.weatherEffectNotice(7, "hello", 3000));
    }

    @Test
    public void bossNoticeUnforced() {
        assertBytes("1401 340044616D69656E20697320746172676574696E6720612072616E646F6D206F70706F6E656E7420666F7220686973204272616E642E"
                        + "D8000000 30750000 00",
                WvsContext.weatherEffectNotice(WeatherEffNoticeType.BossDamien,
                        "Damien is targeting a random opponent for his Brand.", 30000));
    }

    @Test
    public void maplePoints() {
        assertBytes("520101D2040000", WvsContext.setMaplePoints(1234));
    }

    @Test
    public void linkedSkills() {
        assertBytes("3A02040000000500000010B8C4040300000000000000", WvsContext.linkedSkillOwnInfo(5, 80001040, 3, 0));
        assertBytes("3A0200000000010200000010B8C40400B4C404", WvsContext.linkedSkillPreset(0, 1, List.of(80001040, 80000000)));
        assertBytes("3A020100000001", WvsContext.linkedSkillPreset(1, 1, null));
        assertBytes("3A02020000000110B8C404", WvsContext.linkedSkillPreset(2, 1, List.of(80001040)));
        assertBytes("3A02030000000110B8C404", WvsContext.linkedSkillPreset(3, 1, List.of(80001040)));
    }

    @Test
    public void bossRewardStorage() {
        assertBytes("A200000000000000000000000000000000000000000000000000", WvsContext.emptyBossRewardStorage());
    }

    @Test
    public void direWolfCurse() {
        assertBytes("FFFF00000000", WvsContext.aranDireWolfCurse(Collections.emptyMap()));
    }

    @Test
    public void deathPenalty() {
        assertBytes("3F020000580200002C0100003200000032000000", WvsContext.deathPenalty(true, 600, 300, 50, 50));
        assertBytes("3F02010058020000C80000003200000032000000", WvsContext.deathPenalty(false, 600, 200, 50, 50));
        assertBytes("3F02020001000000", WvsContext.deathPenaltyCleared());
    }

    @Test
    public void customTitle() {
        assertBytes("EB02010000000200000004006E616D65008005BB46E6170200000000", WvsContext.setUserCustomTitle(1, 2, "name", FileTime.fromType(FileTime.Type.MAX_TIME)));
    }

    @Test
    public void extraSystemTypesFollowTheV272ClientSwitch() {
        assertBytes("2F02B3247D3F230000000000", WvsContext.extraSystemInit());
        assertBytes("2F02B3247D3F3000", WvsContext.extraSystemGaugesCleared());
        assertBytes("2F02B3247D3F3100016E000000B80B00000100000001AB0701000001", WvsContext.extraSystemGauge(1, 110, 3000, true, 1));
    }

    @Test
    public void extraSystemGaugeSlots() {
        assertBytes("2F02B3247D3F3100000000000023D991FD0000000001AB0700000001",
                WvsContext.extraSystemGauge(0, 0, -40773341, false, 1));
        assertBytes("2F02B3247D3F3100010000000023D991FD0000000001AB0701000002",
                WvsContext.extraSystemGauge(1, 0, -40773341, false, 2));
        assertBytes("2F02B3247D3F3100020000000022D991FD0000000001AB0702000003",
                WvsContext.extraSystemGauge(2, 0, -40773342, false, 3));
    }

    @Test
    public void resetItems() {
        assertBytes("C700010900000001", WvsContext.skillResetItemResult(9));
        assertBytes("C800010900000001", WvsContext.abilityResetItemResult(9));
    }

    @Test
    public void stackSkill() {
        assertBytes("FFFF8913000003FFFFFFFF", WvsContext.stackSkillRequestResult(5001, 3));
    }

    @Test
    public void partyQuestRanking() {
        assertBytes("A20100000000000000000000000000000000", WvsContext.partyQuestRankingResult(Collections.emptyList(), true));
        assertBytes("A2010000000000000000FFFFFFFF00000000", WvsContext.partyQuestRankingResult(Collections.emptyList(), false));
    }

    @Test
    public void monsterCollection() {
        assertBytes("EB01030000000000000000000000", WvsContext.monsterCollectionResult(MonsterCollectionResultType.FullInventory, null));
        // v271's result reader (145B3C230): 8 shows nothing, 9 the box notice, 10 too few slots, 12 all out exploring
        assertBytes("EB01080000000000000000000000", WvsContext.monsterCollectionResult(MonsterCollectionResultType.ExploreBegin, null));
        assertBytes("EB01090000000000000000000000", WvsContext.monsterCollectionResult(MonsterCollectionResultType.ExplorationBoxSuccess, null));
        assertBytes("EB010A0000000000000000000000", WvsContext.monsterCollectionResult(MonsterCollectionResultType.NotEnoughExplorationSlots, null));
        assertBytes("EB010C0000000000000000000000", WvsContext.monsterCollectionResult(MonsterCollectionResultType.AllMonstersExploring, null));
    }

    @Test
    public void monsterCollectionRewardClaimed() {
        assertBytes("EB01" + "00000000" + "01000000" + "71272500" + "01000000",
                WvsContext.monsterCollectionResult(MonsterCollectionResultType.CollectionCompletionRewardSuccess, List.of(new Tuple<>(2434929, 1))));
    }

    @Test
    public void skillUseResultEndsWithMinusOne() {
        assertBytes("B000" + "002BAE9809" + "FFFFFFFF", WvsContext.skillUseResult(false, 161001003));
    }

    @Test
    public void monsterCollectionExploreBegin() {
        assertBytes("EB01080000000000000000000000", WvsContext.monsterCollectionResult(MonsterCollectionResultType.ExploreBegin, null));
    }

    @Test
    public void emoticons() {
        assertBytes("FFFF000000", WvsContext.emoticonResult(EmoticonType.UnlockGroupChatSlot, 0, (short) 0, (short) 0, ""));
        assertBytes("FFFF080300E8030000616200000000000000000000000000000000000000", WvsContext.emoticonResult(EmoticonType.AddEmoticonShortcut, 1000, (short) 2, (short) 3, "ab"));
    }

    @Test
    public void itemPouchOnOff() {
        assertBytes("F7000101", WvsContext.cashPetPickUpOnOffResult(true, true));
        assertBytes("F7000001", WvsContext.cashPetPickUpOnOffResult(false, true));
    }

    @Test
    public void memorialFlameWindow() {
        assertBytes("6401010000000100000000000000000000CC421F000400000000000000", WvsContext.memorialFlameResult(equip(1), List.of(), 2048716, 4));
    }

    private static Equip equip(int id) {
        Equip equip = new Equip();
        equip.setType(Item.Type.EQUIP);
        equip.setItemId(1002000 + id);
        return equip;
    }
}
