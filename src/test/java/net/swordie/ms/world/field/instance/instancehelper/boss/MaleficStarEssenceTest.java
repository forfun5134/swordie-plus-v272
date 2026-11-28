package net.swordie.ms.world.field.instance.instancehelper.boss;

import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelOutboundHandlerAdapter;
import io.netty.channel.ChannelPromise;
import io.netty.channel.embedded.EmbeddedChannel;
import net.swordie.ms.ServerConstants;
import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.jwzlib.WzFile;
import net.swordie.ms.jwzlib.WzObject;
import net.swordie.ms.jwzlib.WzProperty;
import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assume.assumeTrue;

/** Malefic Star's Essences of Illusion: the object's events, and what bossYmir's event graph does with them. */
public class MaleficStarEssenceTest {

    private static final int SERIAL = 3765;

    private static Char fighter() {
        Char chr = new Char();
        chr.setAvatarData(new AvatarData());
        CharacterStat cs = new CharacterStat(true);
        cs.setPosMap(410025100);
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

    private static void fire(MaleficStarInstanceHelper h, Char chr, int serial, String event) {
        int handler = MaleficStarInstanceHelper.ESSENCE_EVENTS.entrySet().stream()
                .filter(e -> e.getValue().equals(event)).findFirst().orElseThrow().getKey();
        h.applyEssenceEvent(chr, serial, handler, event);
    }

    @Test
    public void illusionCleanseTakesPreyAndStar() {
        var h = new MaleficStarInstanceHelper();
        Char chr = fighter();
        h.setRoom(1);
        fire(h, chr, 1, "Detect_expired_1"); // Prey 50 to start from
        h.setRoom(0);
        fire(h, chr, SERIAL, "Essence_Add");
        assertEquals(1, h.contextValue(chr, "EssenceCount"));
        fire(h, chr, SERIAL, "Detect_1");
        assertEquals(0, h.contextValue("Detect"));
        assertEquals(10, h.contextValue("Prey"));
        assertEquals(800, h.contextValue("Star"));
        assertEquals(0, h.contextValue("IsAltarAlive"));
        fire(h, chr, SERIAL, "Essence_Subtract");
        assertEquals(0, h.contextValue(chr, "EssenceCount"));
    }

    @Test
    public void realityCleanseRaisesThePillars() {
        var h = new MaleficStarInstanceHelper();
        Char chr = fighter();
        h.setRoom(1);
        fire(h, chr, SERIAL, "Detect_1");
        assertEquals(1, h.contextValue("IsAltarAlive"));
        assertEquals(1000, h.contextValue("Star"));
        assertEquals(0, h.contextValue("Detect"));
    }

    @Test
    public void twoEssencesNeedBothCleansed() {
        var h = new MaleficStarInstanceHelper();
        Char chr = fighter();
        fire(h, chr, SERIAL, "Detect_2");
        assertEquals(500, h.contextValue("Detect"));
        assertEquals(1000, h.contextValue("Star"));
        fire(h, chr, SERIAL + 1, "Detect_2");
        assertEquals(0, h.contextValue("Detect"));
        assertEquals(800, h.contextValue("Star"));
    }

    @Test
    public void fadedEssencesCostStarInTheIllusionAndPreyInReality() {
        var h = new MaleficStarInstanceHelper();
        Char chr = fighter();
        fire(h, chr, 1, "Detect_1"); // Star 800
        fire(h, chr, 2, "Detect_expired_1");
        assertEquals(900, h.contextValue("Star"));
        fire(h, chr, 3, "Detect_expired_2");
        assertEquals(950, h.contextValue("Star"));
        h.setRoom(1);
        fire(h, chr, 4, "Detect_expired_1");
        fire(h, chr, 5, "Detect_expired_2");
        assertEquals(75, h.contextValue("Prey"));
        assertEquals(950, h.contextValue("Star"));
    }

    @Test
    public void everyClientReportingTheSameHandlerCountsOnce() {
        var h = new MaleficStarInstanceHelper();
        Char chr = fighter();
        fire(h, chr, SERIAL, "Essence_Add");
        fire(h, chr, SERIAL, "Essence_Add");
        assertEquals(1, h.contextValue(chr, "EssenceCount"));
        fire(h, chr, SERIAL, "Detect_2");
        fire(h, chr, SERIAL, "Detect_2");
        assertEquals(500, h.contextValue("Detect"));
    }

    @Test
    public void essenceEventsMatchTheObjectData() {
        assumeTrue("no v272 wz folder", Files.isRegularFile(
                Path.of(ServerConstants.WZ_DIR, "Mob.wz", "BossPattern", "BossObject.img.xml")));
        WzFile mobWz = new WzFile(ServerConstants.WZ_DIR + "/Mob.wz");
        WzObject<?, ?> handlers = mobWz.getChildByPath(
                "BossPattern/BossObject.img/" + MaleficStarInstanceHelper.ESSENCE_OBJECT + "/Event/handler");
        assertNotNull(handlers);
        Map<Integer, String> fromData = new HashMap<>();
        for (Object o : handlers.getChildren().values()) {
            WzObject<?, ?> handler = (WzObject<?, ?>) o;
            String name = stringAt(handler, "info/customEventName");
            if (intAt(handler, "info/handlerType") == 5 && name != null) {
                fromData.put(Integer.parseInt(handler.getName()), name);
            }
        }
        assertEquals(fromData, MaleficStarInstanceHelper.ESSENCE_EVENTS);
    }

    @Test
    public void valuesMatchTheFieldSetData() {
        assumeTrue("no v272 wz folder", Files.isRegularFile(
                Path.of(ServerConstants.WZ_DIR, "Mob.wz", "BossPattern", "BossFieldSetInfo.img.xml")));
        WzFile mobWz = new WzFile(ServerConstants.WZ_DIR + "/Mob.wz");
        WzObject<?, ?> ymir = mobWz.getChildByPath("BossPattern/BossFieldSetInfo.img/bossYmir/Event");
        assertNotNull(ymir);
        String table = "conditionValue/0/singleValueSelector/SingleValueSelector/SingleValueDifficulty/DifficultyTable/";
        // Event 6 handlers 27-30: Detect_expired_1 (Prey in reality, Star in the illusion), Detect_expired_2
        int[][] expired = {{27, 0}, {28, 1}, {30, 2}, {29, 3}};
        int[][] want = {MaleficStarInstanceHelper.EXPIRED_PREY[0], MaleficStarInstanceHelper.EXPIRED_STAR[0],
                MaleficStarInstanceHelper.EXPIRED_PREY[1], MaleficStarInstanceHelper.EXPIRED_STAR[1]};
        for (int[] e : expired) {
            WzObject<?, ?> info = ymir.getChildByPath("6/handler/" + e[0] + "/info");
            for (int d = 0; d < 2; d++) {
                assertEquals("handler " + e[0] + " difficulty " + d, want[e[1]][d],
                        intAt(info, table + "difficulty/0" + d + "/value"));
            }
        }
        assertEquals(MaleficStarInstanceHelper.DETECT_ONE, intAt(ymir.getChildByPath("6/handler/8/info"),
                table + "common/value"));
        assertEquals(MaleficStarInstanceHelper.DETECT_ONE, intAt(ymir.getChildByPath("6/handler/33/info"),
                table + "common/value"));
        assertEquals(MaleficStarInstanceHelper.DETECT_HALF, intAt(ymir.getChildByPath("6/handler/9/info"),
                table + "common/value"));
        assertEquals(MaleficStarInstanceHelper.DETECT_HALF, intAt(ymir.getChildByPath("6/handler/34/info"),
                table + "common/value"));
        assertEquals(MaleficStarInstanceHelper.CLEANSE_PREY, intAt(ymir.getChildByPath("0/handler/42/info"),
                table + "common/value"));
        assertEquals(MaleficStarInstanceHelper.CLEANSE_STAR, intAt(ymir.getChildByPath("0/handler/17/info"),
                table + "common/value"));
    }

    private static int intAt(WzObject<?, ?> node, String path) {
        return node != null && node.getChildByPath(path) instanceof WzProperty<?> p ? p.getIntValue()
                : Integer.MIN_VALUE;
    }

    private static String stringAt(WzObject<?, ?> node, String path) {
        return node.getChildByPath(path) instanceof WzProperty<?> p && p.getValue() != null
                ? p.getValue().toString() : null;
    }
}
