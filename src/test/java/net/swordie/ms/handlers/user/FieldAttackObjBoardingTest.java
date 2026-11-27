package net.swordie.ms.handlers.user;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.PacketBytes;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.life.FieldAttackObj;
import net.swordie.ms.util.Position;
import net.swordie.ms.world.field.Field;
import org.junit.Test;
import org.mockito.ArgumentCaptor;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Boarding a turret. The request is the 272.3 client's own (Esfera Guardian, console-20261126-1756.log): it went
 * unanswered, and the client takes no further turret request until FIELD_ATTACK_RESULT_BOARD comes.
 */
public class FieldAttackObjBoardingTest {

    private static final int CHAR_ID = 2;
    private static final int TURRET = 0x0F425E;
    private static final String BOARD_REQUEST = "5E 42 0F 00 99 08 00 00 D7 00 00 00";

    private static InPacket in(String hex) {
        String[] parts = hex.split(" ");
        byte[] b = new byte[parts.length];
        for (int i = 0; i < parts.length; i++) {
            b[i] = (byte) Integer.parseInt(parts[i], 16);
        }
        return new InPacket(b);
    }

    private static Field fieldWith(FieldAttackObj obj) {
        Field field = mock(Field.class);
        when(field.getLifeByObjectID(TURRET)).thenReturn(obj);
        return field;
    }

    private static Char chr(Field field) {
        Char chr = mock(Char.class);
        when(chr.getId()).thenReturn(CHAR_ID);
        when(chr.getField()).thenReturn(field);
        return chr;
    }

    private static FieldAttackObj turret(int reservedFor) {
        FieldAttackObj obj = new FieldAttackObj(18, 0, new Position(2300, 100), true);
        obj.setReserveID(reservedFor);
        return obj;
    }

    private static String body(OutPacket out) {
        return PacketBytes.hex(out);
    }

    @Test
    public void theTurretKeptForThePlayerTakesThemOn() {
        Field field = fieldWith(turret(CHAR_ID));
        Char chr = chr(field);

        FieldAttackObjHandler.handleBoarding(chr, in(BOARD_REQUEST));

        ArgumentCaptor<OutPacket> sent = ArgumentCaptor.forClass(OutPacket.class);
        verify(field).broadcastPacket(sent.capture());
        assertEquals(OutHeader.FIELD_ATTACK_RESULT_BOARD.getValue(), sent.getValue().getHeader());
        // object id, boarded, the skipped int, the rider
        assertTrue(body(sent.getValue()), body(sent.getValue()).endsWith("5E 42 0F 00 01 00 00 00 00 02 00 00 00"));
    }

    @Test
    public void anotherPlayersTurretIsRefusedButTheClientIsAnswered() {
        Field field = fieldWith(turret(99));
        Char chr = chr(field);

        FieldAttackObjHandler.handleBoarding(chr, in(BOARD_REQUEST));

        verify(field, never()).broadcastPacket(org.mockito.ArgumentMatchers.any(OutPacket.class));
        ArgumentCaptor<OutPacket> sent = ArgumentCaptor.forClass(OutPacket.class);
        verify(chr).write(sent.capture());
        assertTrue(body(sent.getValue()), body(sent.getValue()).endsWith("5E 42 0F 00 00 00 00 00 00 02 00 00 00"));
    }

    @Test
    public void gettingOffIsAnswered() {
        Field field = fieldWith(turret(CHAR_ID));
        Char chr = chr(field);

        FieldAttackObjHandler.handleGetOff(chr, in("5E 42 0F 00 01"));

        ArgumentCaptor<OutPacket> sent = ArgumentCaptor.forClass(OutPacket.class);
        verify(field).broadcastPacket(sent.capture());
        assertEquals(OutHeader.FIELD_ATTACK_RESULT_GET_OFF.getValue(), sent.getValue().getHeader());
        assertTrue(body(sent.getValue()), body(sent.getValue()).endsWith("5E 42 0F 00 01"));
    }

    @Test
    public void theVerifiedOpcodes() {
        assertEquals(2977, OutHeader.FIELD_ATTACK_RESULT_BOARD.getValue());
        assertEquals(2978, OutHeader.FIELD_ATTACK_RESULT_GET_OFF.getValue());
        assertEquals(828, net.swordie.ms.handlers.header.InHeader.USER_FIELD_ATTACK_OBJ_REQUEST_BOARDING.getValue());
        assertEquals(829, net.swordie.ms.handlers.header.InHeader.USER_FIELD_ATTACK_OBJ_REQUEST_GET_OFF.getValue());
    }
}
