package net.swordie.ms.handlers.item;

import net.swordie.ms.client.character.items.VioletCubeChoice;
import net.swordie.ms.connection.InPacket;
import org.junit.Assert;
import org.junit.Test;

import java.util.List;

/** The Enhance window cube calls, decoded. */
public class CubeRpcRequestTest {

    // then B, reply header 555, call id 0x12345678
    private static final String TRAILER = " 00 2B 02 78 56 34 12";
    private static final int CALL_ID = 0x12345678;

    @Test
    public void uniCubeUse() {
        CubeRpcRequest req = decode("DE 20 9C 26 00 00 07 05 00 00 00 F6 FF FF FF 09 00 00 00" + TRAILER);
        Assert.assertEquals(CubeRpcRequest.Kind.UniCubeUse, req.kind());
        Assert.assertEquals(5, req.cubeSlot());
        Assert.assertEquals(-10, req.equipPos());
        Assert.assertEquals(CALL_ID, req.callId());
    }

    @Test
    public void uniCubeAgainSendsNoSlot() {
        CubeRpcRequest req = decode("DE 20 9C 26 00 00 06 F6 FF FF FF FF FF FF FF" + TRAILER);
        Assert.assertEquals(CubeRpcRequest.Kind.UniCubeUse, req.kind());
        Assert.assertEquals(-1, req.cubeSlot());
        Assert.assertEquals(-10, req.equipPos());
    }

    @Test
    public void uniCubeKeepAndRevert() {
        CubeRpcRequest keep = decode("DE 20 9C 26 01 00 01 01" + TRAILER);
        Assert.assertEquals(CubeRpcRequest.Kind.UniCubeConfirm, keep.kind());
        Assert.assertTrue(keep.keep());
        Assert.assertFalse(decode("DE 20 9C 26 01 00 01 00" + TRAILER).keep());
    }

    @Test
    public void bonusUniCubeUseSendsShorts() {
        CubeRpcRequest req = decode("DA FE 77 E4 01 00 03 05 00 F6 FF" + TRAILER);
        Assert.assertEquals(CubeRpcRequest.Kind.BonusUniCubeUse, req.kind());
        Assert.assertEquals(5, req.cubeSlot());
        Assert.assertEquals(-10, req.equipPos());
        Assert.assertEquals(CALL_ID, req.callId());
    }

    @Test
    public void bonusUniCubeKeepAndRevert() {
        CubeRpcRequest revert = decode("DA FE 77 E4 00 00 07 00 00 00 00 F6 FF 00 00 00 00" + TRAILER);
        Assert.assertEquals(CubeRpcRequest.Kind.BonusUniCubeConfirm, revert.kind());
        Assert.assertEquals(-10, revert.equipPos());
        Assert.assertFalse(revert.keep());
        Assert.assertTrue(decode("DA FE 77 E4 00 00 07 00 00 00 00 F6 FF 01 00 00 00" + TRAILER).keep());
    }

    @Test
    public void violetCubeUseWithoutTheEquip() {
        CubeRpcRequest req = decode("72 75 A7 21 00 00 01 05 00" + TRAILER);
        Assert.assertEquals(CubeRpcRequest.Kind.VioletCubeUse, req.kind());
        Assert.assertEquals(5, req.cubeSlot());
        Assert.assertEquals(0, req.equipPos());
    }

    @Test
    public void violetPickSendsOptionIds() {
        // compact 2, options 40041 and 20043
        CubeRpcRequest req = decode("72 75 A7 21 01 00 01 04 69 9C 00 00 4B 4E 00 00" + TRAILER);
        Assert.assertEquals(CubeRpcRequest.Kind.VioletCubePick, req.kind());
        Assert.assertEquals(List.of(40041, 20043), req.picks());
        Assert.assertEquals(CALL_ID, req.callId());
    }

    @Test
    public void bonusUniCubeKeepFromTheClient() {
        // [1: Bonus Unicube 5062523] [2: equip 1] [4: keep 1]
        CubeRpcRequest keep = decode("DA FE 77 E4 00 00 07 7B 3F 4D 00 01 00 01 00 00 00" + TRAILER);
        Assert.assertEquals(CubeRpcRequest.Kind.BonusUniCubeConfirm, keep.kind());
        Assert.assertEquals(1, keep.equipPos());
        Assert.assertTrue(keep.keep());
        Assert.assertEquals(CALL_ID, keep.callId());
    }

    @Test
    public void violetPickMatchesEachRolledLineOnce() {
        VioletCubeChoice rolled = new VioletCubeChoice(null, (short) 0, 2, List.of(40041, 20041, 40041, 20043));
        Assert.assertEquals(List.of(0, 2), PotentialCubes.matchPicks(rolled, List.of(40041, 40041)));
        Assert.assertEquals(List.of(3, 1), PotentialCubes.matchPicks(rolled, List.of(20043, 20041)));
        Assert.assertNull(PotentialCubes.matchPicks(rolled, List.of(20041, 20041)));
        Assert.assertNull(PotentialCubes.matchPicks(rolled, List.of(12345)));
    }

    @Test
    public void familyUseAndPick() {
        CubeRpcRequest use = decode("FE AF E5 FB 00 00 03 06 05 00 00 00 06 00 00 00 07 00 00 00 F5 FF FF FF"
                + TRAILER);
        Assert.assertEquals(CubeRpcRequest.Kind.CubeUse, use.kind());
        Assert.assertEquals(List.of(5, 6, 7), use.cubeSlots());
        Assert.assertEquals(-11, use.equipPos());
        Assert.assertTrue(use.complete());
        CubeRpcRequest pick = decode("FE AF E5 FB 01 00 00" + TRAILER);
        Assert.assertEquals(CubeRpcRequest.Kind.CubePick, pick.kind());
        Assert.assertEquals(-1, pick.pick());
    }

    private static CubeRpcRequest decode(String hex) {
        String[] parts = hex.trim().split("\\s+");
        byte[] b = new byte[parts.length];
        for (int i = 0; i < parts.length; i++) {
            b[i] = (byte) Integer.parseInt(parts[i], 16);
        }
        return CubeRpcRequest.decode(new InPacket(b));
    }
}
