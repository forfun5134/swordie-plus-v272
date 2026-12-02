package net.swordie.ms.client.character;

import net.swordie.ms.ServerConstants;
import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.client.jobs.cygnus.Noblesse;
import net.swordie.ms.constants.JobConstants;
import net.swordie.ms.constants.SkillConstants;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.mockutil.WorldTestUtil;
import net.swordie.ms.world.WorldType;
import org.junit.Assume;
import org.junit.Rule;
import org.junit.Test;

import javax.xml.stream.XMLInputFactory;
import javax.xml.stream.XMLStreamConstants;
import javax.xml.stream.XMLStreamReader;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Stream;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * Skill.wz disable=1 skills stay out of the skill records (login and CHANGE_SKILL_RECORD_RESULT), as on GMS, for every
 * job file of Skill.wz; the other skills of those files are still listed. Kain's 2nd job showed [Possess] Strike Arrow
 * and [Possess] Scattering Shot twice: the disabled 63100100 / 63100104 beside the real 63101100 / 63101104.
 * The disable=1 skills of the beginner files are still listed, as on GMS (a Dawn Warrior's login lists Blessing of the
 * Fairy, Empress's Blessing and Noble Mind): left out, Zero's Temple Recall, Burst Jump and Burst Step and every
 * character's blessings showed at level 0 in the skill window.
 */
public class DisabledSkillRecordTest {
    private static final int SKILL_RECORD_ENTRY_BYTES = 16;
    private static final int[] KAIN_DISABLED = {63100100, 63100104};
    private static final int[] KAIN_LISTED = {63101100, 63101104};

    @Rule public StandInDatabase db = new StandInDatabase();

    private record WzSkills(Set<Integer> disabled, Set<Integer> enabled) {
    }

    private static Path skillWz() {
        Path dir = Path.of(ServerConstants.WZ_DIR, "Skill.wz");
        Assume.assumeTrue("no " + dir, Files.isRegularFile(dir.resolve("6310.img.xml")));
        return dir;
    }

    /** Every skill node of the job files (n.img/skill/id) and whether it has disable=1. */
    private static WzSkills scan(Path dir) throws Exception {
        Set<Integer> disabled = new TreeSet<>();
        Set<Integer> enabled = new TreeSet<>();
        XMLInputFactory factory = XMLInputFactory.newInstance();
        List<Path> files;
        try (Stream<Path> s = Files.list(dir)) {
            files = s.filter(p -> p.getFileName().toString().matches("\\d+\\.img\\.xml")).sorted().toList();
        }
        for (Path file : files) {
            try (InputStream in = Files.newInputStream(file)) {
                XMLStreamReader r = factory.createXMLStreamReader(in);
                int depth = 0;
                int skillDepth = -1;
                Integer current = null;
                boolean off = false;
                while (r.hasNext()) {
                    int ev = r.next();
                    if (ev == XMLStreamConstants.START_ELEMENT) {
                        depth++;
                        String name = r.getAttributeValue(null, "name");
                        if (depth == 2 && "skill".equals(name)) {
                            skillDepth = depth;
                        } else if (skillDepth > 0 && depth == skillDepth + 1 && name != null && name.matches("\\d+")) {
                            current = Integer.parseInt(name);
                            off = false;
                        } else if (current != null && depth == skillDepth + 2 && "disable".equals(name)) {
                            String v = r.getAttributeValue(null, "value");
                            off = v != null && !"0".equals(v.trim());
                        }
                    } else if (ev == XMLStreamConstants.END_ELEMENT) {
                        if (current != null && depth == skillDepth + 1) {
                            (off ? disabled : enabled).add(current);
                            current = null;
                        }
                        if (depth == skillDepth) {
                            skillDepth = -1;
                        }
                        depth--;
                    }
                }
                r.close();
            } catch (IOException e) {
                throw new IOException(file.toString(), e);
            }
        }
        return new WzSkills(disabled, enabled);
    }

    private static Skill skill(int id) {
        Skill s = new Skill();
        s.setSkillId(id);
        s.setRootId(id / 10000);
        s.setCurrentLevel(1);
        s.setMasterLevel(1);
        s.setMaxLevel(1);
        return s;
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
    public void everyDisabledSkillOfSkillWzIsLeftOutOfTheRecordAndTheOthersStay() throws Exception {
        WzSkills wz = scan(skillWz());
        assertFalse(wz.disabled().isEmpty());
        assertTrue("Kain's disabled Possess skills", wz.disabled().containsAll(List.of(63100100, 63100104)));

        Set<Integer> disabledRoots = new HashSet<>();
        List<Skill> skills = new ArrayList<>();
        List<Integer> wrong = new ArrayList<>();
        List<Integer> expected = new ArrayList<>();
        for (int id : wz.disabled()) {
            if (!SkillData.isDisabled(id)) {
                wrong.add(id);
            }
            disabledRoots.add(id / 10000);
            skills.add(skill(id));
            if (JobConstants.isBeginnerJob(SkillConstants.getSkillRootFromSkill(id))
                    && SkillConstants.getLevelSourceSkill(id) == 0) {
                expected.add(id);
            }
        }
        for (int id : wz.enabled()) {
            if (disabledRoots.contains(id / 10000)) {
                if (SkillData.isDisabled(id)) {
                    wrong.add(id);
                }
                skills.add(skill(id));
                if (!SkillData.isUnnamedSixthJobSkill(id) && SkillConstants.getLevelSourceSkill(id) == 0) {
                    expected.add(id);
                }
            }
        }
        assertEquals("skills whose disable flag the server reads wrong", List.of(), wrong);

        List<Integer> listed = changeSkillRecordIds(skills);
        assertEquals("every skill of those files but the disabled ones of a job file", expected, listed);
    }

    @Test
    public void kainsLoginRecordListsEachPossessSkillOnce() {
        skillWz();
        Char chr = WorldTestUtil.player(WorldType.Normal);
        chr.setSkills(ConcurrentHashMap.newKeySet());
        for (int id : KAIN_DISABLED) {
            chr.addSkill(skill(id));
        }
        for (int id : KAIN_LISTED) {
            chr.addSkill(skill(id));
        }
        OutPacket out = new OutPacket();
        CharEncoder.encodeSkillsV271(chr, out);
        InPacket in = new InPacket(out.getData());
        in.decodeByte();
        int n = in.decodeShort();
        List<Integer> ids = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            ids.add(in.decodeInt());
            in.decodeInt();
            in.decodeLong();
            if (CharEncoder.needsMasterLevelV271(ids.get(i))) {
                in.decodeInt();
            }
        }
        assertEquals(List.of(KAIN_LISTED[0], KAIN_LISTED[1]), ids);
        for (int id : KAIN_DISABLED) {
            assertTrue("the server keeps " + id, chr.getSkill(id) != null);
        }
    }
    /** Ids and levels of a login skill record. */
    private static Map<Integer, Integer> loginRecord(Char chr) {
        OutPacket out = new OutPacket();
        CharEncoder.encodeSkillsV271(chr, out);
        InPacket in = new InPacket(out.getData());
        in.decodeByte();
        int n = in.decodeShort();
        Map<Integer, Integer> levels = new LinkedHashMap<>();
        for (int i = 0; i < n; i++) {
            int id = in.decodeInt();
            levels.put(id, in.decodeInt());
            in.decodeLong();
            if (CharEncoder.needsMasterLevelV271(id)) {
                in.decodeInt();
            }
        }
        return levels;
    }

    // Zero's beginner tab: Temple Recall, Divine Aura, Burst Jump, Burst Step, Dual Combat, Rhinne's Protection,
    // Resolution Time (all disable=1 in 10000.img)
    private static final int[] ZERO_BEGINNER = {100001262, 100000263, 100001265, 100001266, 100001268, 100001269,
            100001270, 100000279};

    @Test
    public void zerosLoginRecordListsItsBeginnerSkillsAtTheirLevels() {
        skillWz();
        Char chr = WorldTestUtil.player(WorldType.Normal);
        chr.getAvatarData().getCharacterStat().setJob(10112);
        chr.setSkills(ConcurrentHashMap.newKeySet());
        for (int id : ZERO_BEGINNER) {
            assertTrue(id + " is disable=1 in Skill.wz", SkillData.isDisabled(id));
            Skill s = skill(id);
            if (id == 100000279) {
                s.setCurrentLevel(5);
                s.setMasterLevel(5);
            }
            chr.addSkill(s);
        }
        Map<Integer, Integer> record = loginRecord(chr);
        for (int id : ZERO_BEGINNER) {
            assertEquals("level of " + id + " in the login record", (Integer) (id == 100000279 ? 5 : 1),
                    record.get(id));
        }
        assertEquals(List.of(100001265), changeSkillRecordIds(List.of(chr.getSkill(100001265))));
    }

    @Test
    public void blessingOfTheFairyFromALevel150CharacterIsListedAtLevel15() {
        skillWz();
        Char chr = WorldTestUtil.player(WorldType.Normal);
        chr.getAvatarData().getCharacterStat().setJob(10112);
        chr.setSkills(ConcurrentHashMap.newKeySet());
        Char other = WorldTestUtil.player(WorldType.Normal);
        other.setId(102);
        other.getAvatarData().getCharacterStat().setName("HeroicTest2");
        other.getAvatarData().getCharacterStat().setJob(112);
        other.getAvatarData().getCharacterStat().setLevel(150);
        chr.getAccount().addCharacter(chr);
        chr.getAccount().addCharacter(other);

        chr.initBlessingSkills();

        int fairy = SkillConstants.getFairyBlessingByJob(chr.getJob());
        assertEquals(100000012, fairy);
        assertTrue("Zero's Blessing of the Fairy is disable=1 in Skill.wz", SkillData.isDisabled(fairy));
        assertEquals("Blessing of the Fairy in the login record", (Integer) 15, loginRecord(chr).get(fairy));
        assertEquals(List.of(fairy), changeSkillRecordIds(List.of(chr.getSkill(fairy))));
    }

    @Test
    public void cygnusBlessingsAndNobleMindAreListed() {
        skillWz();
        Char chr = WorldTestUtil.player(WorldType.Normal);
        chr.getAvatarData().getCharacterStat().setJob(1112);
        chr.setSkills(ConcurrentHashMap.newKeySet());
        int[] ids = {10000012, 10000073, 10000202};
        for (int id : ids) {
            chr.addSkill(skill(id));
        }
        Map<Integer, Integer> record = loginRecord(chr);
        for (int id : ids) {
            assertEquals("level of " + id + " in the login record", (Integer) 1, record.get(id));
        }
    }

    /** GMS lists only 10001254: a 272 Dawn Warrior login has no 10001253, which the client still casts (up + jump). */
    @Test
    public void cygnusLoginRecordListsElementalShiftOnce() {
        skillWz();
        for (short job : new short[]{1000, 1112, 1212, 1312, 1412, 1512}) {
            Char chr = WorldTestUtil.player(WorldType.Normal);
            chr.getAvatarData().getCharacterStat().setJob(job);
            chr.setSkills(ConcurrentHashMap.newKeySet());
            chr.addSkill(skill(Noblesse.ELEMENTAL_SHIFT_HIGH));
            chr.addSkill(skill(Noblesse.ELEMENTAL_SHIFT_FLASH));
            Map<Integer, Integer> record = loginRecord(chr);
            assertEquals("job " + job, Set.of(Noblesse.ELEMENTAL_SHIFT_FLASH), record.keySet());
            assertEquals(List.of(Noblesse.ELEMENTAL_SHIFT_FLASH), changeSkillRecordIds(List.copyOf(chr.getSkills())));
            assertTrue("the server keeps the upward jump", chr.getSkill(Noblesse.ELEMENTAL_SHIFT_HIGH) != null);
        }
    }
}
