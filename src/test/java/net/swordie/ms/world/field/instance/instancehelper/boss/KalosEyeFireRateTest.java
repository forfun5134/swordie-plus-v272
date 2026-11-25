package net.swordie.ms.world.field.instance.instancehelper.boss;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.constants.BossConstants;
import net.swordie.ms.enums.Stat;
import net.swordie.ms.loaders.containerclasses.FieldInfo;
import net.swordie.ms.util.Position;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.world.field.instance.Instance;
import net.swordie.ms.world.field.instance.instancehelper.InstanceHelper;
import org.junit.Before;
import org.junit.Test;

import java.lang.reflect.Method;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.junit.Assert.assertEquals;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * The Eyes fire once per interval however often the client asks. The 272 client asks again (type 3 sub 5 or 6) once the
 * interval it was given has passed since its last volley (0x1431bf1b0 / 0x1431a4c00); powered up it waits the
 * powered-up interval from the wake packet, and with a 0 there it asks on every answer.
 */
public class KalosEyeFireRateTest {

    private static final int EXTREME = 3;
    private static final int PENITENCE_FIRE = 5, ABYSS_FIRE = 6;
    private static final int LASERS = 18, VOLLEY = 22;

    private final List<OutPacket> sent = new CopyOnWriteArrayList<>();
    private Char chr;
    private KalosInstanceHelper helper;

    @Before
    public void extremePhaseOneWithBothEyesAwake() throws Exception {
        FieldInfo info = mock(FieldInfo.class);
        Field field = new Field(BossConstants.KALOS_P1_FIELDS[EXTREME]) {
            @Override
            public void broadcastPacket(OutPacket outPacket) {
                sent.add(outPacket);
            }

            @Override
            public FieldInfo getInfo() {
                return info;
            }
        };
        chr = new Char() {
            @Override
            public void write(OutPacket outPacket) {
                sent.add(outPacket);
            }
        };
        chr.setId(1);
        chr.setAvatarData(new AvatarData());
        chr.getAvatarData().setCharacterStat(new CharacterStat(true));
        chr.setStat(Stat.mhp, 1000);
        chr.setStat(Stat.hp, 1000);
        chr.setPosition(new Position(100, 398));
        chr.setField(field);
        field.getChars().add(chr);

        Instance instance = mock(Instance.class);
        when(instance.getProperty(BossConstants.KALOS_MODE_KEY)).thenReturn(EXTREME);
        when(instance.getField(anyInt())).thenReturn(field);
        helper = new KalosInstanceHelper();
        Method setInstance = InstanceHelper.class.getDeclaredMethod("setInstance", Instance.class);
        setInstance.setAccessible(true);
        setInstance.invoke(helper, instance);
        long later = System.currentTimeMillis() + 600_000;
        set("structuresOn", true);
        set("activationAt", later);
        set("secondActivationAt", later);
        boolean[] awake = (boolean[]) get("awake");
        awake[0] = true;
        awake[1] = true;
        int[] needed = (int[]) get("needed");
        needed[0] = 3;
        needed[1] = 3;
        sent.clear();
    }

    private Object get(String name) throws Exception {
        java.lang.reflect.Field f = KalosInstanceHelper.class.getDeclaredField(name);
        f.setAccessible(true);
        return f.get(helper);
    }

    private void set(String name, Object value) throws Exception {
        java.lang.reflect.Field f = KalosInstanceHelper.class.getDeclaredField(name);
        f.setAccessible(true);
        f.set(helper, value);
    }

    private void tick() throws Exception {
        Method tick = KalosInstanceHelper.class.getDeclaredMethod("p1Tick");
        tick.setAccessible(true);
        tick.invoke(helper);
    }

    /** What the client does: ask with the last seq it was given. */
    private void ask(int sub, String seqField) throws Exception {
        int seq = (int) get(seqField);
        byte[] body = ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt(seq).array();
        helper.onRequest(chr, 3, sub, new InPacket(body));
    }

    private long count(int sub) {
        return sent.stream().filter(p -> {
            ByteBuffer b = ByteBuffer.wrap(p.getData()).order(ByteOrder.LITTLE_ENDIAN);
            return p.getData().length >= 10 && b.getInt(2) == 3 && b.getInt(6) == sub;
        }).count();
    }

    private void cooldownOver(int eye) throws Exception {
        long[] last = (long[]) get("lastFireAt");
        last[eye] -= 60_000;
    }

    @Test
    public void aBurstOfLaserRequestsInsideTheCooldownFiresOnce() throws Exception {
        for (int i = 0; i < 20; i++) {
            ask(PENITENCE_FIRE, "laserSeq");
        }
        assertEquals(1, count(LASERS));
    }

    @Test
    public void aBurstOfArrowRequestsInsideTheCooldownFiresOnce() throws Exception {
        for (int i = 0; i < 20; i++) {
            ask(ABYSS_FIRE, "volleySeq");
        }
        assertEquals(1, count(VOLLEY));
    }

    @Test
    public void anEarlyRequestIsAnsweredOnceItsCooldownIsOver() throws Exception {
        ask(PENITENCE_FIRE, "laserSeq");
        ask(PENITENCE_FIRE, "laserSeq");
        tick();
        assertEquals(1, count(LASERS));

        cooldownOver(0);
        tick();
        tick();
        assertEquals(2, count(LASERS));
    }

    @Test
    public void aRequestAfterTheCooldownFiresRightAway() throws Exception {
        ask(ABYSS_FIRE, "volleySeq");
        cooldownOver(1);
        ask(ABYSS_FIRE, "volleySeq");
        assertEquals(2, count(VOLLEY));
    }

    @Test
    public void anEyePutDownBeforeItsCooldownEndsDoesNotFireLater() throws Exception {
        ask(PENITENCE_FIRE, "laserSeq");
        ask(PENITENCE_FIRE, "laserSeq");
        ((boolean[]) get("awake"))[0] = false;
        cooldownOver(0);
        tick();
        assertEquals(1, count(LASERS));
    }
}
