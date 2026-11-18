package net.swordie.ms.client.character;

import net.swordie.ms.client.Account;
import net.swordie.ms.client.character.BurningWindows.Kind;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.constants.ServerFeatures;
import net.swordie.ms.handlers.header.OutHeader;

import java.util.List;

/**
 * The account's Burning block the v272 client keeps for its creation dialog (272 0x1407d97b0, read into the login
 * context at 0x5e8): SELECT_WORLD_RESULT carries it and BURNING_COUNTS replaces it. The dialog's checks (272 0x143ccb290)
 * offer Tera Burning only while tera is 0, Hyper Burning MAX only while hyperMax is 0 and hyperMaxOpen is set, and the
 * Quanah World Leap choice only while quanah is 0. Once Hyper Burning MAX is used GMS also sets the bits of its two burning
 * types (5 and 6, 0x60) in the last int, which the dialog reads at 272 0x1407d9870.
 */
public record BurningCounts(int tera, int hyperMax, int quanah, boolean hyperMaxOpen) {

    public static BurningCounts of(Account acc) {
        return new BurningCounts(0, BurningModule.offersHyper(acc, ServerFeatures.forAccount(acc)) ? 0 : 1,
                BurningModule.challengerHyperCharacters(acc), true);
    }

    public void encode(OutPacket outPacket) {
        outPacket.encodeInt(0);
        outPacket.encodeInt(tera);
        outPacket.encodeInt(hyperMax);
        outPacket.encodeInt(0);
        outPacket.encodeInt(0);
        outPacket.encodeInt(quanah);
        outPacket.encodeInt(0);
        outPacket.encodeByte(hyperMaxOpen);
        outPacket.encodeInt(0);
        outPacket.encodeInt(hyperMax > 0 ? usedHyperTypes() : 0);
    }

    static int usedHyperTypes() {
        int bits = 0;
        for (Kind kind : List.of(Kind.HYPER, Kind.HYPER_EXISTING)) {
            BurningWindows.Window w = BurningWindows.of(kind);
            if (w != null) {
                bits |= 1 << w.clientType();
            }
        }
        return bits;
    }

    /** BURNING_COUNTS: GMS v272 sends it right before CHARACTER_BURNING when a burn is set at character select. */
    public OutPacket packet() {
        OutPacket outPacket = new OutPacket(OutHeader.BURNING_COUNTS);
        encode(outPacket);
        return outPacket;
    }
}
