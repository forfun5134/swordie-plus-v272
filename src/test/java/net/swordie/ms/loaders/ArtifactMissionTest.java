package net.swordie.ms.loaders;

import net.swordie.ms.jwzlib.*;
import org.junit.*;
import java.nio.file.*;
import java.util.*;
import static org.junit.Assert.*;

public class ArtifactMissionTest {
    private WzObject<?,?> root;
    @Before public void load() {
        root=new WzFile("src/test/resources/heroic-v271/artifact/Etc.wz").getChild("Artifact.img");
        ArtifactData.loadFromWz(root);
    }
    @After public void restore(){ArtifactData.loadFromWz(new WzFile("src/test/resources/heroic-v271/artifact/Etc.wz").getChild("Artifact.img"));}
    @Test public void allVerifiedPredicateFormsLoad()throws Exception {
        var rows=Files.readAllLines(Path.of("src/test/resources/heroic-v271/artifact-missions.tsv"));
        assertEquals(rows.size()-1,ArtifactData.getSpecialMissions().size());int active=0;
        Set<String> forms=new HashSet<>();
        for(String row:rows.subList(1,rows.size())){
            var fields=row.split("\t");var m=ArtifactData.getSpecialMissions().get(Integer.parseInt(fields[0]));assertNotNull(row,m);
            assertEquals(fields[1],m.expression());assertEquals(fields[2].isEmpty()?0:Integer.parseInt(fields[2]),m.exp());assertEquals(fields[3].isEmpty()?0:Integer.parseInt(fields[3]),m.points());
            if(m.disabled()){assertFalse(m.supported());continue;}
            assertTrue(row,m.supported());forms.add(m.type());active++;
        }
        assertEquals(278,active);assertEquals(Set.of("qrexIntValue","setQuestComplete","symbolLevelUp","monsterCollectionCount"),forms);
        assertTrue(ArtifactData.getSpecialMissionsForQuest(34120).stream().anyMatch(m->m.id()==12));
    }
    @Test public void comparisonsRequireTheVerifiedThreshold() {
        var rank=ArtifactData.getSpecialMissions().get(0);assertFalse(rank.compares(101));assertTrue(rank.compares(102));assertTrue(rank.compares(103));
        var first=ArtifactData.getBossSpecialMissions(8881103).get(0);assertFalse(first.compares(0));assertTrue(first.compares(1));assertFalse(first.compares(2));
    }
    @Test public void aDisabledHuntMissionCannotBeCompleted() {
        assertNotNull(ArtifactData.getHuntMission(8800102));
        var mission=(WzProperty<?>)root.getChildByPath("huntMission/mission/4");
        mission.getChildren().put("disabled",new WzProperty<>("disabled",1,WzProperty.Type.COMPRESSED_INTEGER));ArtifactData.loadFromWz(root);
        assertNull(ArtifactData.getHuntMission(8800102));
        assertNotNull(ArtifactData.getHuntMission(8850011));
    }
    @Test public void unknownPredicateFailsClosed() {
        var type=(WzProperty<String>)root.getChildByPath("specialMission/12/type");type.setValue("futurePredicate");ArtifactData.loadFromWz(root);
        assertFalse(ArtifactData.getSpecialMissions().get(12).supported());
    }
    @Test public void unsupportedAndOrAndExtraConditionsCannotBecomeEmptySuccess() {
        for(String type:List.of("and","or")){
            ((WzProperty<String>)root.getChildByPath("specialMission/12/type")).setValue(type);ArtifactData.loadFromWz(root);
            assertFalse(ArtifactData.getSpecialMissions().get(12).supported());
        }
        ((WzProperty<String>)root.getChildByPath("specialMission/12/type")).setValue("setQuestComplete");
        var check=(WzProperty<?>)root.getChildByPath("specialMission/12/check");
        check.getChildren().put("unknown",new WzProperty<>("unknown",1,WzProperty.Type.COMPRESSED_INTEGER));ArtifactData.loadFromWz(root);
        assertFalse(ArtifactData.getSpecialMissions().get(12).supported());
    }
    @Test public void bossFirstClearIncludesEveryVerifiedRecordNamespace() {
        for(int quest:List.of(39389,39390,39392,65468,65848))
            assertTrue("Missing boss record "+quest,ArtifactData.getSpecialMissionsForQuest(quest).stream().anyMatch(ArtifactData.SpecialMission::bossRecord));
        assertFalse(ArtifactData.getSpecialMissions().get(0).bossRecord());
        assertFalse(ArtifactData.getBossSpecialMissions(9601623).isEmpty());
    }
}
