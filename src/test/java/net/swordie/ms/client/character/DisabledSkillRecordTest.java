package net.swordie.ms.client.character;

import net.swordie.ms.ServerConstants;
import net.swordie.ms.client.character.skills.Skill;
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
import java.util.List;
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
        for (int id : wz.disabled()) {
            if (!SkillData.isDisabled(id)) {
                wrong.add(id);
            }
            disabledRoots.add(id / 10000);
            skills.add(skill(id));
        }
        List<Integer> expected = new ArrayList<>();
        for (int id : wz.enabled()) {
            if (disabledRoots.contains(id / 10000)) {
                if (SkillData.isDisabled(id)) {
                    wrong.add(id);
                }
                skills.add(skill(id));
                expected.add(id);
            }
        }
        assertEquals("skills whose disable flag the server reads wrong", List.of(), wrong);

        List<Integer> listed = changeSkillRecordIds(skills);
        assertEquals("every skill of those files but the disabled ones", expected, listed);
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
}
