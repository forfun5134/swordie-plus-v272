package net.swordie.ms.connection.packet.model;

import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.enums.MasterPieceFailReason;

/** What the open Masterpiece or Luna Crystal window gets back: the item it made, or why nothing was made. */
public final class MasterPieceReward {
    private final Item item;
    private final MasterPieceFailReason reason;

    private MasterPieceReward(Item item, MasterPieceFailReason reason) {
        this.item = item;
        this.reason = reason;
    }

    public static MasterPieceReward of(Item item) {
        return new MasterPieceReward(item, null);
    }

    public static MasterPieceReward fail(MasterPieceFailReason reason) {
        return new MasterPieceReward(null, reason);
    }

    public boolean isSuccess() {
        return item != null;
    }

    public Item getItem() {
        return item;
    }

    public MasterPieceFailReason getReason() {
        return reason;
    }

    public void encode(OutPacket outPacket) {
        outPacket.encodeByte(isSuccess());
        if (isSuccess()) {
            outPacket.encode(item);
        } else {
            outPacket.encodeInt(reason.getVal());
        }
    }
}
