package net.swordie.ms.client.character;

import net.swordie.ms.ServerConstants;
import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.client.jobs.cygnus.Noblesse;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.constants.SkillConstants;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.mockutil.WorldTestUtil;
import net.swordie.ms.world.WorldType;
import org.junit.Rule;
import org.junit.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * Elemental Shift upward jump (10001253, invisible=1 in 1000.img) takes its level from Elemental Shift (10001254)
 * in the client (v272 0x141121500, 0x145a781c0) and must not be sent as a second skill record.
 */
public class CygnusElementalShiftTest {
    private static final int SKILL_RECORD_ENTRY_BYTES = 16;

    @Rule public StandInDatabase db = new StandInDatabase();

    private static Skill skill(int id) {
        Skill s = new Skill();
        s.setSkillId(id);
        s.setRootId(id / 10000);
        s.setCurrentLevel(1);
        s.setMasterLevel(1);
        s.setMaxLevel(1);
        return s;
    }

    private static List<Integer> loginSkillIds(Char chr) {
        OutPacket out = new OutPacket();
        CharEncoder.encodeSkillsV271(chr, out);
        InPacket in = new InPacket(out.getData());
        in.decodeByte();
        int n = in.decodeShort();
        List<Integer> ids = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            int id = in.decodeInt();
            ids.add(id);
            in.decodeInt();
            in.decodeLong();
            if (CharEncoder.needsMasterLevelV271(id)) {
                in.decodeInt();
            }
        }
        return ids;
    }

    private static List<Integer> changeSkillRecordIds(List<Skill> skills) {
        InPacket in = new InPacket(WvsContext.changeSkillRecordResult(skills).getData());
        in.decodeShort();
        in.decodeByte();
        in.decodeByte();
        int n = in.decodeShort();
        List<Integer> ids = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            ids.add(in.decodeInt());
            in.decodeArr(SKILL_RECORD_ENTRY_BYTES);
        }
        return ids;
    }

    @Test
    public void elementalShiftHighUsesFlashAsLevelSource() {
        assertEquals(Noblesse.ELEMENTAL_SHIFT_FLASH, SkillConstants.getLevelSourceSkill(Noblesse.ELEMENTAL_SHIFT_HIGH));
        assertEquals(Noblesse.ELEMENTAL_SHIFT_FLASH, SkillConstants.getOriginalSkillForSlv(Noblesse.ELEMENTAL_SHIFT_HIGH));
        assertEquals(0, SkillConstants.getLevelSourceSkill(Noblesse.ELEMENTAL_SHIFT_FLASH));
        assertTrue(SkillData.isLeftOutOfSkillRecords(Noblesse.ELEMENTAL_SHIFT_HIGH));
        assertFalse(SkillData.isLeftOutOfSkillRecords(Noblesse.ELEMENTAL_SHIFT_FLASH));
    }

    @Test
    public void newNoblesseGetsOnlyOneElementalShiftSkill() {
        GameDataAssume.skills();
        Char chr = WorldTestUtil.player(WorldType.Normal);
        chr.setSkills(ConcurrentHashMap.newKeySet());
        chr.getAvatarData().getCharacterStat().setJob(1000);

        new Noblesse(chr);

        assertNotNull("visible Elemental Shift", chr.getSkill(Noblesse.ELEMENTAL_SHIFT_FLASH));
        assertEquals(1, chr.getSkillLevel(Noblesse.ELEMENTAL_SHIFT_FLASH));
        assertNull("hidden upward jump has no separate skill record", chr.getSkill(Noblesse.ELEMENTAL_SHIFT_HIGH));
        assertEquals("upward jump still resolves to level 1", 1, chr.getSkillLevel(Noblesse.ELEMENTAL_SHIFT_HIGH));
    }

    @Test
    public void existingCygnusWithBothIdsOnlySendsOneElementalShiftInRecords() {
        Char chr = WorldTestUtil.player(WorldType.Normal);
        chr.setSkills(ConcurrentHashMap.newKeySet());
        chr.getAvatarData().getCharacterStat().setJob(1112);
        chr.addSkill(skill(Noblesse.ELEMENTAL_SHIFT_HIGH));
        chr.addSkill(skill(Noblesse.ELEMENTAL_SHIFT_FLASH));

        assertEquals(List.of(Noblesse.ELEMENTAL_SHIFT_FLASH), loginSkillIds(chr));
        assertEquals(List.of(Noblesse.ELEMENTAL_SHIFT_FLASH),
                changeSkillRecordIds(List.of(chr.getSkill(Noblesse.ELEMENTAL_SHIFT_HIGH),
                        chr.getSkill(Noblesse.ELEMENTAL_SHIFT_FLASH))));
    }

    @Test
    public void cygnusTutorialScriptsDoNotGrantElementalShiftHigh() throws IOException {
        for (String name : new String[]{"enter_130030000.py", "enter_993166400.py"}) {
            String content = Files.readString(Path.of(ServerConstants.SCRIPT_DIR, "field", name), StandardCharsets.UTF_8);
            assertFalse(name + " should not grant 10001253", content.contains("10001253"));
            assertTrue(name + " should still grant 10001254", content.contains("10001254"));
        }
    }
}
