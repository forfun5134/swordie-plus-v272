package net.swordie.ms.client.jobs.shine;

import net.swordie.ms.client.Account;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.client.character.skills.info.SkillUseInfo;
import net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.enums.BaseStat;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.life.ImmovableObj;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.util.Position;
import net.swordie.ms.world.field.Field;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Sadalsuud places an immovable object of type 3 under Sia, which the client needs before it draws the hourglass.
 * The layout follows the client's reader; the type and the values are inferred.
 */
public class SiaSadalsuudHourglassTest {

    private static final int SLV = 30;
    private static final int CHR_ID = 18212;
    private static final int FIELD_ID = 450001010;
    private static final int OID = 7001;
    private static final int X = 312;
    private static final int Y = -146;

    @Rule
    public StandInDatabase db = new StandInDatabase();

    private final Set<ImmovableObj> objs = new LinkedHashSet<>();
    private final List<OutPacket> broadcast = new ArrayList<>();
    private final List<Integer> order = new ArrayList<>();
    private final List<OutPacket> written = new ArrayList<>();
    private Field field;
    private Char chr;
    private SiaAstelle sia;

    @Before
    public void aSiaInAField() {
        GameDataAssume.skills();
        field = mock(Field.class);
        when(field.getId()).thenReturn(FIELD_ID);
        when(field.getImmovableObjs()).thenReturn(objs);
        doAnswer(i -> {
            ImmovableObj io = i.getArgument(0);
            io.setField(field);
            io.setObjectId(OID + objs.size());
            objs.add(io);
            io.broadcastSpawnPacket(null, null);
            return null;
        }).when(field).spawnImmovableObj(any(ImmovableObj.class));
        doAnswer(i -> {
            ImmovableObj io = i.getArgument(0);
            objs.remove(io);
            io.broadcastLeavePacket();
            return null;
        }).when(field).removeImmovableObj(any(ImmovableObj.class));
        doAnswer(i -> {
            OutPacket p = i.getArgument(0);
            order.add(p.getHeader());
            return broadcast.add(p);
        }).when(field).broadcastPacket(any(OutPacket.class));
        chr = new Char() {
            @Override
            public void write(OutPacket outPacket) {
                order.add(outPacket.getHeader());
                written.add(outPacket);
            }

            @Override
            public Field getField() {
                return field;
            }

            @Override
            public Position getPosition() {
                return new Position(X, Y);
            }

            @Override
            public int getTotalStat(BaseStat stat) {
                return 0;
            }
        };
        chr.setAvatarData(new AvatarData());
        chr.getAvatarData().setCharacterStat(new CharacterStat(true));
        chr.setQuestManager(new QuestManager(chr));
        chr.setId(CHR_ID);
        chr.setAccount(new Account(18213, WorldId.Bera.getVal()));
        chr.setSkills(new HashSet<>());
        chr.setSkillCoolTimes(new HashMap<>());
        chr.getAvatarData().getCharacterStat().setJob(18212);
        chr.getAvatarData().getCharacterStat().setLevel(260);
        sia = new SiaAstelle(chr);
        chr.setJobHandler(sia);
    }

    private void cast() {
        sia.handleSkill(chr, chr.getTemporaryStatManager(), SiaAstelle.STELLAR_XII_SADALSUUD, SLV, null, new SkillUseInfo());
    }

    private static ByteBuffer body(OutPacket p) {
        return ByteBuffer.wrap(p.getData(), 2, p.getData().length - 2).slice().order(ByteOrder.LITTLE_ENDIAN);
    }

    private List<OutPacket> sent(OutHeader header) {
        return broadcast.stream().filter(p -> p.getHeader() == header.getValue()).toList();
    }

    @Test
    public void theCastPlacesOneHourglassObjectUnderHer() {
        cast();

        assertTrue(chr.getTemporaryStatManager().hasStat(CharacterTemporaryStat.ShineMageHourglass));
        List<OutPacket> created = sent(OutHeader.IMMOVABLE_OBJ_CREATED);
        assertEquals(1, created.size());
        ByteBuffer b = body(created.get(0));
        assertEquals(4 + 4 + 9 * 4, b.remaining());
        assertEquals(CHR_ID, b.getInt());
        assertEquals(1, b.getInt());
        assertEquals("owner", CHR_ID, b.getInt());
        assertEquals("oid", OID, b.getInt());
        assertEquals("type", 3, b.getInt());
        assertEquals("skill", SiaAstelle.STELLAR_XII_SADALSUUD, b.getInt());
        assertEquals("field", FIELD_ID, b.getInt());
        assertEquals("x", X, b.getInt());
        assertEquals("y", Y, b.getInt());
        assertEquals("duration (Skill.wz time 20 s)", 20000, b.getInt());
        assertEquals("extra", 0, b.getInt());
    }

    // the client takes the burst's 20 s delay from Sadalsuud's extraSkillInfo entry 0 (as GMS's HEXA Wish Unending
    // blasts name their entries), so the hourglass goes off by itself without a second press
    @Test
    public void theBurstIsRegisteredWithItsSkillDataEntry() {
        cast();

        List<OutPacket> extra = written.stream()
                .filter(p -> p.getHeader() == OutHeader.REGISTER_EXTRA_SKILL.getValue()).toList();
        assertEquals(1, extra.size());
        ByteBuffer b = body(extra.get(0));
        assertEquals(SiaAstelle.STELLAR_XII_SADALSUUD, b.getInt());
        assertEquals(1, b.getShort());
        assertEquals("wave", 0, b.getInt());
        assertEquals(SiaAstelle.SADALSUUD_BURST, b.getInt());
        b.getInt();
        b.getInt();
        b.getShort();
        assertEquals("delay", 0, b.getInt());
        assertEquals(1, b.getInt());
        assertEquals("extraSkillInfo entry", 0, b.getInt());
    }

    @Test
    public void theObjectGoesOutBeforeTheStat() {
        cast();

        int created = order.indexOf((int) OutHeader.IMMOVABLE_OBJ_CREATED.getValue());
        int stat = order.indexOf((int) OutHeader.TEMPORARY_STAT_SET.getValue());
        assertTrue("created " + created + ", stat " + stat, created >= 0 && stat > created);
    }

    @Test
    public void aSecondCastReplacesTheFirstObject() {
        cast();
        cast();

        assertEquals(1, objs.size());
        assertEquals(1, sent(OutHeader.IMMOVABLE_OBJ_REMOVED).size());
    }

    @Test
    public void theObjectGoesWhenTheHourglassEnds() {
        cast();
        chr.getTemporaryStatManager().removeStat(CharacterTemporaryStat.ShineMageHourglass);

        assertTrue(objs.isEmpty());
        List<OutPacket> removed = sent(OutHeader.IMMOVABLE_OBJ_REMOVED);
        assertEquals(1, removed.size());
        ByteBuffer b = body(removed.get(0));
        assertEquals(CHR_ID, b.getInt());
        assertEquals(1, b.getInt());
        assertEquals(OID, b.getInt());
        assertFalse(b.hasRemaining());
    }

    @Test
    public void theObjectGoesWhenSheLeavesTheField() {
        cast();
        sia.onWarp(field, mock(Field.class));

        assertTrue(objs.isEmpty());
        assertEquals(1, sent(OutHeader.IMMOVABLE_OBJ_REMOVED).size());
    }
}
