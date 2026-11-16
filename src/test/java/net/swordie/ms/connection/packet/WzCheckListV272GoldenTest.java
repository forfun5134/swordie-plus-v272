package net.swordie.ms.connection.packet;

import org.junit.Assert;
import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * WZ_CHECK_LIST as GMS v272 sent it at login (gms-1111-v272-1111-night 2233 Login.txt 22:33:18.667, the same 391 names
 * in all 23 v272 logins): picked from a client folder's files, the names come out as GMS listed them.
 */
public class WzCheckListV272GoldenTest {

    @Test
    public void namesFromAClientFolderMatchGms() throws Exception {
        Path file = Paths.get(WzCheckListV272GoldenTest.class.getResource("/login/wz-check-list-272.txt").toURI());
        List<String> gms = Files.readAllLines(file, StandardCharsets.UTF_8).stream().filter(s -> !s.isEmpty()).toList();
        List<String> folder = new ArrayList<>(gms);
        folder.addAll(List.of("BlackCipher\\BlackCipher64.aes", "Data.wz", "Data\\Sound\\Sound.wz",
                "Data\\Character\\Cap\\_Canvas\\_Canvas.wz", "MapleStory_Launcher.exe"));
        Collections.shuffle(folder, new Random(272));
        Assert.assertEquals(gms, ClientFileLists.wzCheckNames(folder));
    }
}
