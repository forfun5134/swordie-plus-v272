package net.swordie.ms.client.character.info;

import net.swordie.ms.client.character.items.BodyPart;

import java.util.Arrays;

/**
 * Created on 2/18/2020.
 *
 * @author Asura
 *
 * The client keeps Beta's links in the 8-byte ZERO_INFO mask (272.1 0x141538990 stores it at ZeroInfo+8), four blocks
 * of 14 bits, one bit a Beta cash slot 1500-1513 (0x1415380c0). 0x1415381c0 tests part << 14 x block, the block of an
 * outfit page coming from quest ex 27043 "preset", the applied cash preset (see {@link #block}).
 */
public enum ZeroInfoCashLinkFlag {
    ZeroEyeAccessory(0x1),
    ZeroHat(0x2),
    ZeroFaceAccessory(0x4),
    ZeroEarrings(0x8),
    ZeroCape(0x10),
    ZeroTop(0x20),
    ZeroGloves(0x40),
    ZeroWeapon(0x80),
    ZeroBottom(0x100),
    ZeroShoes(0x200),
    ZeroRing1(0x400),
    ZeroRing2(0x800),
    ZeroPendant(0x1000),
    ZeroExtendedPendant(0x2000),
    ;
    public static final int PAGE_BITS = 14;
    public static final String APPLIED_KEY = "preset";

    private int val;

    ZeroInfoCashLinkFlag(int val) {
        this.val = val;
    }

    public int getVal() {
        return val;
    }

    public long bitIn(int block) {
        return (long) val << (PAGE_BITS * block);
    }

    /** The outfit pages ZERO_SHARE_CASH_EQUIP_PART names: -1 the worn outfit, 0-2 the cash presets. */
    public static boolean isPage(int page) {
        return page >= -1 && page <= 2;
    }

    /**
     * The block of an outfit page's links, as the client finds it (0x1407d3340 for the worn outfit, 0x1407d33a0 for a
     * preset page): with no preset applied the worn outfit is block 0 and page p block p + 1; with preset v applied
     * the worn outfit is block v, page v block 3 and the other pages their own number.
     */
    public static int block(int page, String applied) {
        if (applied == null || applied.isEmpty()) {
            return page + 1;
        }
        int v;
        try {
            v = Integer.parseInt(applied.trim());
        } catch (NumberFormatException e) {
            v = 0;
        }
        if (page == -1) {
            return v >= 0 && v < 3 ? v : 0;
        }
        return v == page ? 3 : page;
    }

    public static long link(long mask, ZeroInfoCashLinkFlag part, int block, boolean share) {
        long bit = part.bitIn(block);
        return share ? mask | bit : mask & ~bit;
    }

    public static ZeroInfoCashLinkFlag getByBetaCashBodyPart(BodyPart bcbp) {
        int bit = bcbp.getVal() - BodyPart.ZeroBase.getVal();
        if (bit < 0 || bit >= PAGE_BITS) {
            return null;
        }
        return Arrays.stream(ZeroInfoCashLinkFlag.values()).filter(f -> f.getVal() == 1 << bit).findFirst().orElse(null);
    }
}