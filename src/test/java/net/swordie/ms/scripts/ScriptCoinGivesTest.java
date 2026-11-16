package net.swordie.ms.scripts;

import org.junit.Assert;
import org.junit.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/**
 * Swordie Coins reach players only through SwordieCoinRewards, which pays nothing while the Swordie Coins setting is
 * off. A script that hands out the coin item itself, as Polo_Out and Fritto_Out did, pays even then.
 */
public class ScriptCoinGivesTest {

    @Test
    public void noScriptGivesSwordieCoinsItself() throws IOException {
        Path scripts = Path.of("scripts");
        Assert.assertTrue("the tests run from the server folder", Files.isDirectory(scripts));
        List<String> found = new ArrayList<>();
        try (Stream<Path> files = Files.walk(scripts)) {
            for (Path p : files.filter(f -> f.toString().endsWith(".py")).toList()) {
                String text = new String(Files.readAllBytes(p), StandardCharsets.ISO_8859_1);
                if (text.contains("giveItem") && (text.contains("SWORDIE_COIN") || text.contains("4310096"))) {
                    found.add(scripts.relativize(p).toString());
                }
            }
        }

        Assert.assertEquals("scripts that give Swordie Coins themselves", List.of(), found);
    }
}
