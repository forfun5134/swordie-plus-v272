package net.swordie.ms.loaders;

import net.swordie.ms.jwzlib.WzFile;
import net.swordie.ms.util.Position;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.nio.file.Files;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class ForceAtomDataTest {
    @Rule public TemporaryFolder folder = new TemporaryFolder();

    @Test
    public void readsMotionRangesAndAppliesTheSelectedType() throws Exception {
        var etc = folder.newFolder("Etc.wz").toPath();
        Files.writeString(etc.resolve("ForceAtomInfo.img.xml"), """
                <imgdir name="ForceAtomInfo.img">
                    <imgdir name="23">
                        <int name="firstImpactMin" value="40"/><int name="firstImpactMax" value="45"/>
                        <int name="secondImpactMin" value="3"/><int name="secondImpactMax" value="5"/>
                        <int name="angleMin" value="0"/><int name="angleMax" value="360"/>
                    </imgdir>
                    <imgdir name="60">
                        <int name="firstImpactMin" value="25"/>
                        <int name="startDelayMin" value="60"/><int name="startDelayMax" value="60"/>
                    </imgdir>
                </imgdir>
                """);
        var motions = ForceAtomData.read(new WzFile(etc.toString()).getChild("ForceAtomInfo.img"));
        var position = new Position(3, 4);
        var debris = motions.get(23).create(1, 1, 100, 2, position);
        assertTrue(debris.getFirstImpact() >= 40 && debris.getFirstImpact() <= 45);
        assertTrue(debris.getSecondImpact() >= 3 && debris.getSecondImpact() <= 5);
        assertTrue(debris.getAngle() >= 0 && debris.getAngle() <= 360);
        assertEquals(0, debris.getStartDelay());
        assertEquals(position, debris.getStartPosition());
        var projection = motions.get(60).create(2, 1, 100, 0, position);
        assertEquals(25, projection.getFirstImpact());
        assertEquals(60, projection.getStartDelay());
    }

    @Test
    public void aRangeRollsItsMaxToo() {
        var range = new ForceAtomData.Range(4, 5);
        boolean max = false;
        for (int i = 0; i < 200 && !max; i++) {
            int roll = range.roll();
            assertTrue(roll >= 4 && roll <= 5);
            max = roll == 5;
        }
        assertTrue(max);
    }
}
