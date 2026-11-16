package net.swordie.ms.loaders;

import net.swordie.ms.jwzlib.WzFile;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.nio.file.Files;

import static org.junit.Assert.*;

public class RidingSkillDataTest {
    @Rule public TemporaryFolder folder = new TemporaryFolder();

    @Test
    public void readsCollectionModelsOutsideNumericSkillImages() throws Exception {
        var skill = folder.newFolder("Skill.wz").toPath();
        Files.writeString(skill.resolve("RidingSkillInfo.img.xml"), """
                <imgdir name="RidingSkillInfo.img">
                  <imgdir name="80001001"><int name="vehicleID" value="1932001"/>
                    <int name="vehicleIDForFemale" value="1932002"/></imgdir>
                  <imgdir name="80001002"><int name="vehicleID" value="1932003"/></imgdir>
                  <imgdir name="80001003"><int name="vehicleID" value="0"/></imgdir>
                  <imgdir name="info"><string name="description" value="metadata"/></imgdir>
                </imgdir>
                """);
        var mounts = RidingSkillData.read(new WzFile(skill.toString()).getChild("RidingSkillInfo.img"));
        assertEquals(2, mounts.size());
        assertEquals(1932001, mounts.get(80001001).forGender(0));
        assertEquals(1932002, mounts.get(80001001).forGender(1));
        assertEquals(1932003, mounts.get(80001002).forGender(1));
        assertFalse(mounts.containsKey(80001003));
    }
}
