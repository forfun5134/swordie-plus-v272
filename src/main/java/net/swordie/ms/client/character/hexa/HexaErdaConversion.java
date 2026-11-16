package net.swordie.ms.client.character.hexa;

import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.constants.HexaConstants;

/**
 * HEXA_SKILL_ERDA_CONVERSION: int type, int (meaning not mapped), then the list of items Sol Erda converts to, or the
 * result of a conversion.
 */
public class HexaErdaConversion {

    public enum Type {
        List(0),
        Convert(1),
        ;

        private final int val;

        Type(int val) {
            this.val = val;
        }

        public int getVal() {
            return val;
        }

        /** @return the type with this number, or null */
        public static Type getByVal(int val) {
            for (Type type : values()) {
                if (type.val == val) {
                    return type;
                }
            }
            return null;
        }
    }

    /** The list's int before its entries and each entry's first int (meaning not mapped). */
    private static final int LIST_UNKNOWN = 1;

    private final Type type;
    private int solErda, itemId, quantity;

    private HexaErdaConversion(Type type) {
        this.type = type;
    }

    /** The items Sol Erda converts to (HexaConstants.ERDA_CONVERSIONS). */
    public static HexaErdaConversion list() {
        return new HexaErdaConversion(Type.List);
    }

    /** This much Sol Erda became quantity of the item. */
    public static HexaErdaConversion converted(int solErda, int itemId, int quantity) {
        HexaErdaConversion c = new HexaErdaConversion(Type.Convert);
        c.solErda = solErda;
        c.itemId = itemId;
        c.quantity = quantity;
        return c;
    }

    public void encode(OutPacket outPacket) {
        outPacket.encodeInt(type.getVal());
        outPacket.encodeInt(0); // meaning not mapped
        switch (type) {
            case List -> {
                outPacket.encodeInt(LIST_UNKNOWN);
                outPacket.encodeInt(HexaConstants.ERDA_CONVERSIONS.length);
                for (int[] conversion : HexaConstants.ERDA_CONVERSIONS) {
                    outPacket.encodeInt(LIST_UNKNOWN);
                    outPacket.encodeInt(conversion[0]);
                    outPacket.encodeInt(conversion[1]);
                }
            }
            case Convert -> {
                outPacket.encodeShort(solErda);
                outPacket.encodeInt(itemId);
                outPacket.encodeInt(quantity);
            }
        }
    }
}
