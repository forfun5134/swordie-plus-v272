package net.swordie.ms.world.field.instance.instancehelper.boss;

import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelOutboundHandlerAdapter;
import io.netty.channel.ChannelPromise;
import io.netty.channel.embedded.EmbeddedChannel;
import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.handlers.PatternHotfixHandler;
import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assume.assumeTrue;

/** First Adversary's Power Cycle: its timing from the pattern data and the Will it costs by Power of Order Level. */
public class FirstAdversaryPowerCycleTest {

    /** The Power Cycle pattern of every mode (00 Easy, 01 Normal, 02 Hard, 04 Extreme) in all three phases. */
    private static final int[] CYCLE_PATTERNS = {
            106900007, 106901007, 106902007, 106904007,
            107400006, 107401006, 107402006, 107404006,
            107900006, 107901006, 107902006, 107904006};

    private static Char fighter() {
        Char chr = new Char();
        chr.setAvatarData(new AvatarData());
        CharacterStat cs = new CharacterStat(true);
        cs.setPosMap(410020100);
        chr.getAvatarData().setCharacterStat(cs);
        chr.setId(0x00CB60E8);
        EmbeddedChannel channel = new EmbeddedChannel(new ChannelOutboundHandlerAdapter() {
            @Override
            public void write(ChannelHandlerContext context, Object message, ChannelPromise promise) {
                promise.setSuccess();
            }
        });
        Client client = new Client(channel, new byte[4], new byte[4]);
        client.setChr(chr);
        client.setFieldTestGate(true);
        chr.setClient(client);
        return chr;
    }

    @Test
    public void willLossByEveryLevel() {
        int[] expected = {200, 100, 0, 0, 0, 0};
        for (int level = 0; level < expected.length; level++) {
            assertEquals("Level " + level, expected[level], FirstAdversaryInstanceHelper.cycleWillLoss(level));
        }
        assertEquals(200, FirstAdversaryInstanceHelper.cycleWillLoss(-1));
        assertEquals(0, FirstAdversaryInstanceHelper.cycleWillLoss(9));
    }

    @Test
    public void intervalMatchesEveryModesCyclePattern() {
        assumeTrue(Files.isRegularFile(Path.of("resources/data/boss-patterns.bin")));
        for (int id : CYCLE_PATTERNS) {
            PatternHotfixHandler.PatternInfo p = PatternHotfixHandler.pattern(id);
            assertNotNull("pattern " + id, p);
            assertEquals("pattern " + id, FirstAdversaryInstanceHelper.CYCLE_INTERVAL_MS, p.cooltimeMs());
        }
        assertEquals(true, FirstAdversaryInstanceHelper.CYCLE_FIRST_MS > FirstAdversaryInstanceHelper.CYCLE_WARNING_MS);
    }

    @Test
    public void cycleTakesWillFromAPlayerWithEnoughLeft() {
        FirstAdversaryInstanceHelper helper = new FirstAdversaryInstanceHelper();
        Char chr = fighter();
        helper.loseCycleWill(chr, 100);
        assertEquals(900, helper.gaugeValue(chr));
        helper.loseCycleWill(chr, 200);
        assertEquals(700, helper.gaugeValue(chr));
    }

    @Test
    public void aCycleDeathCostsOnlyTheWillLeft() {
        FirstAdversaryInstanceHelper helper = new FirstAdversaryInstanceHelper();
        Char chr = fighter();
        assertEquals(200, helper.deathCost(chr));
        helper.cycleKills.put(chr.getId(), 100);
        assertEquals(100, helper.deathCost(chr));
        helper.cycleKills.remove(chr.getId());
        assertEquals(200, helper.deathCost(chr));
    }
}
