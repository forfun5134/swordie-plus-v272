package net.swordie.ms.client.jobs.adventurer.magician;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.SkillStat;
import net.swordie.ms.client.character.skills.info.AttackInfo;
import net.swordie.ms.client.character.skills.info.MobAttackInfo;
import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.life.AffectedArea;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.util.Position;
import net.swordie.ms.util.Rect;
import net.swordie.ms.world.field.Field;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.mockito.MockedStatic;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Bolt Barrage from the 272 client's cast (console-20261117-130646.log line 54968) to the one area the client strikes
 * from (AFFECTED_AREA_CREATED as 0x141899780 reads it, the bolts as 0x14122c210 reads them; Skill.wz v272 40002.img
 * 400021040: subTime 210, lt -150,-695, rb 150,10).
 */
public class BoltBarrageTest {

    private static final String CAST = "4A 44 40 13 FF FF FF FF 26 D6 D7 17 01 00 00 00 70 63 4F E1 03 7D 82 3E 53 E6 35 E7 00"
            + " 01 00 00 02 00 00 00 00 00 00 02 01 00 00 00 20 01 00 00 0E 00 55 73 65 72 20 4D 61 73 73 20 41 72 65 61"
            + " 00 00 00 00 65 FE C7 01 00 08 00 00 00 2D FF FF FF C7 01 00 00 F5 FF FF FF C7 01 00 00 BD 00 00 00 C7 01 00 00"
            + " 85 01 00 00 C7 01 00 00 4D 02 00 00 C7 01 00 00 15 03 00 00 C7 01 00 00 DD 03 00 00 C7 01 00 00 A5 04 00 00"
            + " C7 01 00 00 FF FF FF FF";

    private static final int SLV = 1;
    private static final int CHAR_ID = 0x120;
    private static final int OBJECT_ID = 0x0F4FC7;
    private static final int SUB_TIME = 210;
    private static final Rect WZ_RECT = new Rect(-150, -695, 150, 10);
    private static final Position CASTER = new Position(-411, 455);
    private static final int BOLTS = 8;
    private static final int FIRST_BOLT_X = -211;
    private static final int BOLT_SPACING = 200;
    private static final int TRAILING_BYTES = 4;
    private static final int OTHER_CHAR_ID = 0x121;
    private static final String CAST_HEAD_TAIL = "65 FE C7 01 00";

    private MockedStatic<SkillData> skillData;
    private Field field;
    private Char chr;

    @Before
    public void setUp() {
        SkillInfo si = new SkillInfo();
        si.setSkillId(IceLightning.BOLT_BARRAGE_TILE);
        si.addSkillStatInfo(SkillStat.subTime, String.valueOf(SUB_TIME));
        si.addRect(WZ_RECT);
        skillData = mockStatic(SkillData.class);
        skillData.when(() -> SkillData.getSkillInfoById(IceLightning.BOLT_BARRAGE_TILE)).thenReturn(si);
        SkillInfo cast = new SkillInfo();
        cast.setSkillId(IceLightning.BOLT_BARRAGE);
        cast.addSkillStatInfo(SkillStat.w, String.valueOf(BOLTS));
        skillData.when(() -> SkillData.getSkillInfoById(IceLightning.BOLT_BARRAGE)).thenReturn(cast);
        field = mock(Field.class);
        when(field.getMobs()).thenReturn(Set.of());
        chr = mock(Char.class);
        when(chr.getId()).thenReturn(CHAR_ID);
        when(chr.getField()).thenReturn(field);
        when(chr.getPosition()).thenReturn(CASTER);
    }

    @After
    public void tearDown() {
        skillData.close();
    }

    private static InPacket fromHex(String hex) {
        String[] parts = hex.trim().split("\\s+");
        byte[] data = new byte[parts.length];
        for (int i = 0; i < parts.length; i++) {
            data[i] = (byte) Integer.parseInt(parts[i], 16);
        }
        return new InPacket(data);
    }

    /** The request up to the cast tail, in 0x1459956e0's order (the same reads as SkillHandler). */
    private static InPacket afterSkillUseHead() {
        InPacket in = fromHex(CAST);
        in.decodeInt();
        in.decodeInt();
        assertEquals(IceLightning.BOLT_BARRAGE, in.decodeInt());
        assertEquals(SLV, in.decodeInt());
        in.decodeInt();
        in.decodeInt();
        in.decodeInt();
        assertEquals(0, in.decodeByte());
        in.decodeByte();
        in.decodeByte();
        in.decodeByte();
        in.decodeShort();
        in.decodeInt();
        in.decodeByte();
        in.decodeByte();
        in.decodeInt();
        assertEquals(CHAR_ID, in.decodeInt());
        assertEquals("User Mass Area", in.decodeString());
        assertEquals(0, in.decodeInt());
        return in;
    }

    @Test
    public void castTailReadsCasterFacingAndEveryBolt() {
        InPacket in = afterSkillUseHead();
        IceLightning.BoltBarrageCast cast = IceLightning.BoltBarrageCast.decode(in, BOLTS);
        assertEquals(CASTER.getX(), cast.casterPosition().getX());
        assertEquals(CASTER.getY(), cast.casterPosition().getY());
        assertFalse(cast.left());
        assertEquals(BOLTS, cast.bolts().size());
        for (int i = 0; i < BOLTS; i++) {
            assertEquals(FIRST_BOLT_X + i * BOLT_SPACING, cast.bolts().get(i).getX());
            assertEquals(CASTER.getY(), cast.bolts().get(i).getY());
        }
        assertEquals(TRAILING_BYTES, in.getUnreadAmount());
    }

    @Test
    public void castSpawnsOneAreaWithEveryBolt() {
        IceLightning.BoltBarrageCast cast = IceLightning.BoltBarrageCast.decode(afterSkillUseHead(), BOLTS);
        AffectedArea aa = IceLightning.spawnBoltBarrage(chr, SLV, cast);
        verify(field).spawnAffectedArea(aa);
        aa.setObjectId(OBJECT_ID);
        assertBytes("8107 C7 4F 0F 00 00 20 01 00 00 30 D6 D7 17 01 00 00 00"
                        + " 97 FE FF FF 10 FF FF FF 3B 05 00 00 D1 01 00 00 00 00 00 00 65 FE C7 01 00 00 00 00 00 00 00 00 00"
                        + " 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 62 07 00 00 00 00 00 00 00 00 00 00 00 01 00"
                        + " 08 00 00 00"
                        + " 01 00 00 00 30 D6 D7 17 01 00 00 00 2D FF FF FF C7 01 00 00 97 FE FF FF 10 FF FF FF C3 FF FF FF D1 01 00 00 D2 00 00 00 D2 00 00 00"
                        + " 02 00 00 00 30 D6 D7 17 01 00 00 00 F5 FF FF FF C7 01 00 00 5F FF FF FF 10 FF FF FF 8B 00 00 00 D1 01 00 00 D2 00 00 00 D2 00 00 00"
                        + " 03 00 00 00 30 D6 D7 17 01 00 00 00 BD 00 00 00 C7 01 00 00 27 00 00 00 10 FF FF FF 53 01 00 00 D1 01 00 00 D2 00 00 00 D2 00 00 00"
                        + " 04 00 00 00 30 D6 D7 17 01 00 00 00 85 01 00 00 C7 01 00 00 EF 00 00 00 10 FF FF FF 1B 02 00 00 D1 01 00 00 D2 00 00 00 D2 00 00 00"
                        + " 05 00 00 00 30 D6 D7 17 01 00 00 00 4D 02 00 00 C7 01 00 00 B7 01 00 00 10 FF FF FF E3 02 00 00 D1 01 00 00 D2 00 00 00 D2 00 00 00"
                        + " 06 00 00 00 30 D6 D7 17 01 00 00 00 15 03 00 00 C7 01 00 00 7F 02 00 00 10 FF FF FF AB 03 00 00 D1 01 00 00 D2 00 00 00 D2 00 00 00"
                        + " 07 00 00 00 30 D6 D7 17 01 00 00 00 DD 03 00 00 C7 01 00 00 47 03 00 00 10 FF FF FF 73 04 00 00 D1 01 00 00 D2 00 00 00 D2 00 00 00"
                        + " 08 00 00 00 30 D6 D7 17 01 00 00 00 A5 04 00 00 C7 01 00 00 0F 04 00 00 10 FF FF FF 3B 05 00 00 D1 01 00 00 D2 00 00 00 D2 00 00 00",
                FieldPacket.affectedAreaCreated(aa));
    }

    @Test
    public void areaLastsOneStepPastTheLastBolt() {
        AffectedArea aa = IceLightning.spawnBoltBarrage(chr, SLV, IceLightning.BoltBarrageCast.decode(afterSkillUseHead(), BOLTS));
        assertEquals(SUB_TIME * (BOLTS + 1), aa.getLifeMs());
    }

    private static String tailWithCount(int count) {
        StringBuilder sb = new StringBuilder(CAST_HEAD_TAIL);
        for (int i = 0; i < 4; i++) {
            sb.append(String.format(" %02X", (count >>> (8 * i)) & 0xFF));
        }
        for (int i = 0; i < Math.max(0, count); i++) {
            sb.append(" 2D FF FF FF C7 01 00 00");
        }
        return sb.toString();
    }

    @Test
    public void castOverTheBoltCountSpawnsNoArea() {
        assertNull(IceLightning.castBoltBarrage(chr, SLV, fromHex(tailWithCount(BOLTS + 1))));
        assertNull(IceLightning.castBoltBarrage(chr, SLV, fromHex(tailWithCount(-1))));
        assertNull(IceLightning.castBoltBarrage(chr, SLV, fromHex(tailWithCount(0))));
        verify(field, never()).spawnAffectedArea(any(AffectedArea.class));
    }

    @Test
    public void castAtTheBoltCountSpawnsTheArea() {
        AffectedArea aa = IceLightning.castBoltBarrage(chr, SLV, fromHex(tailWithCount(BOLTS)));
        verify(field).spawnAffectedArea(aa);
        assertEquals(BOLTS, aa.getStrikes().size());
    }

    private AffectedArea spawnedArea() {
        AffectedArea aa = IceLightning.spawnBoltBarrage(chr, SLV, IceLightning.BoltBarrageCast.decode(afterSkillUseHead(), BOLTS));
        aa.setObjectId(OBJECT_ID);
        when(field.getLifeByObjectID(AffectedArea.class, OBJECT_ID)).thenReturn(aa);
        return aa;
    }

    private static AttackInfo boltHit() {
        AttackInfo ai = new AttackInfo();
        ai.skillId = IceLightning.BOLT_BARRAGE_TILE;
        ai.affectedAreaObjId = OBJECT_ID;
        List<MobAttackInfo> hits = new ArrayList<>();
        hits.add(new MobAttackInfo());
        ai.mobAttackInfo = hits;
        return ai;
    }

    @Test
    public void hitWithoutAnAreaLandsNothing() {
        AttackInfo ai = boltHit();
        IceLightning.keepBoltHits(chr, ai);
        assertTrue(ai.mobAttackInfo.isEmpty());
    }

    @Test
    public void hitThroughSomeoneElsesAreaLandsNothing() {
        spawnedArea();
        Char other = mock(Char.class);
        when(other.getId()).thenReturn(OTHER_CHAR_ID);
        when(other.getField()).thenReturn(field);
        AttackInfo ai = boltHit();
        IceLightning.keepBoltHits(other, ai);
        assertTrue(ai.mobAttackInfo.isEmpty());
    }

    @Test
    public void eachStrikeLandsOnceAndTheNextHitNothing() {
        spawnedArea();
        for (int i = 0; i < BOLTS; i++) {
            AttackInfo ai = boltHit();
            IceLightning.keepBoltHits(chr, ai);
            assertEquals(1, ai.mobAttackInfo.size());
        }
        AttackInfo extra = boltHit();
        IceLightning.keepBoltHits(chr, extra);
        assertTrue(extra.mobAttackInfo.isEmpty());
    }
}
