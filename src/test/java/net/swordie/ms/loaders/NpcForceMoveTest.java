package net.swordie.ms.loaders;

import net.swordie.ms.jwzlib.WzFile;
import net.swordie.ms.life.npc.Npc;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class NpcForceMoveTest {
    @Rule public TemporaryFolder folder = new TemporaryFolder();

    private Npc read(String info) throws Exception {
        Path npcWz = folder.newFolder("Npc.wz").toPath();
        Files.writeString(npcWz.resolve("9111000.img.xml"), "<imgdir name=\"9111000.img\"><imgdir name=\"info\">" + info
                + "</imgdir></imgdir>");
        return NpcData.fromWz(new WzFile(npcWz.toString()).getChild("9111000.img"));
    }

    @Test
    public void forceMoveAfterTheIllustrationIsRead() throws Exception {
        Npc npc = read("<imgdir name=\"illustration2\"><imgdir name=\"face\"><string name=\"spine\" value=\"talk\"/>"
                + "</imgdir></imgdir><int name=\"forceMove\" value=\"1\"/><int name=\"hideName\" value=\"1\"/>");
        assertTrue(npc.isForceMove());
        assertFalse(npc.isMove());
        assertTrue(npc.deepCopy().isForceMove());
    }

    @Test
    public void moveAloneIsNoForceMove() throws Exception {
        Npc npc = read("<int name=\"move\" value=\"1\"/>");
        assertTrue(npc.isMove());
        assertFalse(npc.isForceMove());
    }
}
