package net.swordie.ms.connection.packet;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.enums.EnterType;
import net.swordie.ms.life.Summon;
import net.swordie.ms.util.Position;
import org.junit.Test;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class SummonHeadTableGoldenTest {

    private static final Path ROWS = Path.of("src", "test", "resources", "gmstables", "summon-heads.tsv");
    private static final int OPCODE_BYTES = 2;

    private static byte[] bytes(String hex) {
        byte[] out = new byte[hex.length() / 2];
        for (int i = 0; i < out.length; i++) {
            out[i] = (byte) Integer.parseInt(hex.substring(2 * i, 2 * i + 2), 16);
        }
        return out;
    }

    private static String hex(byte[] data, int from) {
        StringBuilder sb = new StringBuilder();
        for (int i = from; i < data.length; i++) {
            sb.append(String.format("%02X", data[i] & 0xff));
        }
        return sb.toString();
    }

    private static EnterType enterType(int val) {
        for (EnterType t : EnterType.values()) {
            if (t.getVal() == val) {
                return t;
            }
        }
        throw new IllegalArgumentException("enter type " + val);
    }

    private static String rebuilt(byte[] gms) {
        ByteBuffer b = ByteBuffer.wrap(gms).order(ByteOrder.LITTLE_ENDIAN);
        Char owner = mock(Char.class);
        when(owner.getId()).thenReturn(b.getInt());
        Summon summon = new Summon(-1);
        summon.setChr(owner);
        summon.setObjectId(b.getInt());
        summon.setSkillID(b.getInt());
        summon.setCharLevel(b.getInt());
        summon.setSlv(b.getInt());
        summon.setPosition(new Position(b.getShort(), b.getShort()));
        summon.setMoveAction(b.get());
        summon.setCurFoothold(b.getShort());
        b.get();
        b.get();
        EnterType enter = enterType(b.get());
        b.getInt();
        b.get();
        summon.setBeforeFirstAttack(b.get() != 0);
        b.getInt();
        int bullet = b.getInt();
        summon.setBulletID(bullet);
        when(owner.getBulletIDForAttack()).thenReturn(bullet);
        b.get();
        summon.setSummonTermMs(b.getInt());
        summon.setAttackActive(b.get() != 0);
        summon.setFlip(b.getInt() == 0);
        b.getInt();
        summon.setMaxWalkDistance(b.getInt());
        if (b.get() != 0) {
            summon.setCount(b.getInt());
            summon.setState(b.getInt());
        }
        return hex(Summoned.summonedCreated(summon, enter).getData(), OPCODE_BYTES);
    }

    @Test
    public void everyHeadVariantMatchesTheGmsBytes() throws IOException {
        List<String> failures = new ArrayList<>();
        int rows = 0;
        for (String line : Files.readAllLines(ROWS, StandardCharsets.UTF_8)) {
            String[] f = line.split("\t", -1);
            if (line.startsWith("#") || f.length < 3 || f[0].equals("skill")) {
                continue;
            }
            rows++;
            String expected = f[2].trim().toUpperCase();
            String ours = rebuilt(bytes(expected));
            if (!expected.equals(ours)) {
                failures.add(f[0] + " expected " + expected + " ours " + ours);
            }
        }
        assertFalse("no golden rows", rows == 0);
        assertEquals(String.join("\n", failures), 0, failures.size());
    }
}
