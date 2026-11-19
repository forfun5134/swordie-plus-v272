package net.swordie.ms.world.mesomarket;

import net.swordie.ms.connection.OutPacket;

/** The Meso Market window's order record (client 272 0x1405de550 / 0x1405de6b0), field by field. */
public final class MesoMarketRecord {
    public static final int A_FIELDS = 10, B_FIELDS = 8;
    /** its size in bytes */
    public static final int SIZE = 4 + 1 + 4 + 4 + 8 + 4 + 4 + A_FIELDS * 4 + 8 + B_FIELDS * 4 + 8;
    /** +40 .. +76: [0] price, [1] amount, [8] 0 buy / 1 sell */
    public static final int PRICE = 0, AMOUNT = 1;
    /** +88 .. +116: [1] buyout units asked, [2] units there, [3] their points */
    public static final int ASKED = 1, THERE = 2, THEIR_POINTS = 3;

    int i8, i16, i20, i32, i36;
    byte b12;
    long l24, l80, l120;
    final int[] a = new int[A_FIELDS];
    final int[] b = new int[B_FIELDS];

    /** the request's side (+32): 1 buy, 2 sell */
    public int side() {
        return i32;
    }

    public int a(int i) {
        return a[i];
    }

    public int b(int i) {
        return b[i];
    }

    void setB(int i, int value) {
        b[i] = value;
    }

    /** the record from its fields in the client's order (the handler decodes them) */
    public static MesoMarketRecord of(int i8, byte b12, int i16, int i20, long l24, int i32, int i36, int[] a, long l80,
                                      int[] b, long l120) {
        MesoMarketRecord r = new MesoMarketRecord();
        r.i8 = i8;
        r.b12 = b12;
        r.i16 = i16;
        r.i20 = i20;
        r.l24 = l24;
        r.i32 = i32;
        r.i36 = i36;
        System.arraycopy(a, 0, r.a, 0, A_FIELDS);
        r.l80 = l80;
        System.arraycopy(b, 0, r.b, 0, B_FIELDS);
        r.l120 = l120;
        return r;
    }

    public void encode(OutPacket out) {
        out.encodeInt(i8);
        out.encodeByte(b12);
        out.encodeInt(i16);
        out.encodeInt(i20);
        out.encodeLong(l24);
        out.encodeInt(i32);
        out.encodeInt(i36);
        for (int v : a) {
            out.encodeInt(v);
        }
        out.encodeLong(l80);
        for (int v : b) {
            out.encodeInt(v);
        }
        out.encodeLong(l120);
    }
}
