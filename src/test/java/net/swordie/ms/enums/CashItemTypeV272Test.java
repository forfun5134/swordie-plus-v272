package net.swordie.ms.enums;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

/** v272 Cash Shop request types against the v271 numbers the handler answers. */
public class CashItemTypeV272Test {

    /** lethe 4.txt 20:31:45.566: GMS v272's meso checkout is 0x41 with the SN (87000122, 7,000,000 mesos taken). */
    @Test
    public void mesoCheckoutMovedOneUp() {
        assertEquals(0x40, CashItemType.v271FromV272((byte) 0x41));
    }

    @Test
    public void lockerUseAndTheLateTypesFollowTheSenders() {
        assertEquals(CashItemType.Req_UseLockerItems.getVal(), CashItemType.v271FromV272((byte) 0x4c));
        assertEquals(0x45, CashItemType.v271FromV272((byte) 0x46));
        assertEquals(0x71, CashItemType.v271FromV272((byte) 0x78));
        assertEquals(0x73, CashItemType.v271FromV272((byte) 0x7a));
    }

    /** 2026-11-11 1620 Cash Shop.txt 16:21:29.515: locker to inventory is 14 in both builds. */
    @Test
    public void typesUpTo0x34KeepTheirNumbers() {
        assertEquals(CashItemType.Req_MoveLtoS.getVal(), CashItemType.v271FromV272((byte) 14));
        assertEquals(CashItemType.Req_Buy.getVal(), CashItemType.v271FromV272((byte) 2));
        assertEquals(CashItemType.Req_ExtraInfo.getVal(), CashItemType.v271FromV272((byte) 0x34));
    }
}
