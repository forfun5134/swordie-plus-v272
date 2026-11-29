package net.swordie.ms.connection.packet;

import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.enums.DropEnterType;
import net.swordie.ms.enums.DropLeaveType;
import net.swordie.ms.enums.ItemGrade;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.life.drop.Drop;
import net.swordie.ms.util.FileTime;
import net.swordie.ms.util.Position;

/**
 * Created on 2/21/2018.
 */
public class DropPool {
    private static int i =0;
    /** ownType 0: only the owner (the drop's owner id) may take the drop. */
    private static final byte OWNED_BY_USER = 0;
    /** collisionPickup 1: the client sends the pick-up request itself when its character touches the drop. */
    private static final int COLLISION_PICKUP = 1;
    /** GMS v272 starts every drop it sends with 0, orbs included. */
    private static final byte ORB_LEADING_BYTE = 0;

    public static OutPacket dropEnterField(Drop drop, Position dropPosition, int charID, DropEnterType dropEnterType) {
        return DropPool.dropEnterField(drop, dropEnterType, 100, 100,
                (byte) 2, dropPosition, charID, dropPosition, 0, true, (short) 0, false,
                (byte) 0, 0, false, false);
    }

    public static OutPacket dropEnterField(Drop drop, Position dropPosition, int charID, boolean canBePickedUpByPet) {
        return DropPool.dropEnterField(drop, DropEnterType.Instant, 100, 100,
                (byte) 2, dropPosition, charID, dropPosition, 0, true, (short) 0, false,
                (byte) 0, 0, false, canBePickedUpByPet);
    }

    /**
     * A touch-to-collect orb (Combo Kill, Elite Champion) at the drop's position, floating in from posFrom: owned by
     * its owner, never expiring, collected by the client on touch.
     */
    public static OutPacket dropEnterFieldCollisionPickUp(Drop drop, DropEnterType dropEnterType, Position posFrom,
                                                          int sourceID) {
        return DropPool.dropEnterField(drop, dropEnterType, 0, 0, OWNED_BY_USER, drop.getPosition(), sourceID, posFrom,
                0, false, (short) 0, false, (byte) 0, COLLISION_PICKUP, true, false,
                FileTime.fromType(FileTime.Type.MAX_TIME), ORB_LEADING_BYTE);
    }

    public static OutPacket dropEnterField(Drop drop, Position dropPositionFrom, Position dropPositionTo, int charID,
                                           boolean canBePickedUpByPet) {
        return DropPool.dropEnterField(drop, DropEnterType.Floating, 100, 100,
                (byte) 2, dropPositionTo, charID, dropPositionFrom, 0, true, (short) 0, false,
                (byte) 0, 0, false, canBePickedUpByPet);
    }

    public static OutPacket dropEnterField(Drop drop, DropEnterType dropEnterType, int rand, int dropSpeed, byte ownType, Position dropPos, int sourceID,
                                           Position tempPos, int delay, boolean unkBool, short fallingVY,
                                           boolean fadeInEffect, byte makeType, int collisionPickup,
                                           boolean prepareCollisionPickUp, boolean canBePickedUpByPet) {
        return dropEnterField(drop, dropEnterType, rand, dropSpeed, ownType, dropPos, sourceID, tempPos, delay, unkBool,
                fallingVY, fadeInEffect, makeType, collisionPickup, prepareCollisionPickUp, canBePickedUpByPet,
                drop.getExpireTime(), drop.getDropType().getVal());
    }

    private static OutPacket dropEnterField(Drop drop, DropEnterType dropEnterType, int rand, int dropSpeed,
                                            byte ownType, Position dropPos, int sourceID, Position tempPos, int delay,
                                            boolean unkBool, short fallingVY, boolean fadeInEffect, byte makeType,
                                            int collisionPickup, boolean prepareCollisionPickUp,
                                            boolean canBePickedUpByPet, FileTime expireTime, byte leadingByte) {
        OutPacket outPacket = new OutPacket(OutHeader.DROP_ENTER_FIELD);

        outPacket.encodeByte(leadingByte);
        outPacket.encodeByte(dropEnterType.getVal());
        outPacket.encodeInt(drop.getObjectId());

        outPacket.encodeByte(drop.isMoney());
        outPacket.encodeInt(drop.getDropMotionType().ordinal()); // 2 = Horizontal, 4 = Vertical movement
        outPacket.encodeInt(dropSpeed);
        outPacket.encodeInt(rand);
        outPacket.encodeInt(drop.getItem() == null ? drop.getMoney() : drop.getItem().getItemId());

        outPacket.encodeInt(drop.getOwnerID());
        outPacket.encodeByte(ownType); // 3 = high drop
        outPacket.encodePosition(dropPos);
        outPacket.encodeShort(0);
        outPacket.encodeShort(0);
        outPacket.encodeShort(0);
        outPacket.encodeShort(0);
        outPacket.encodeInt(sourceID);
        outPacket.encodeInt(0);
        outPacket.encodeLong(0);
        outPacket.encodeInt(0);
        outPacket.encodeByte(0);
        outPacket.encodeLong(0);
        outPacket.encodeInt(0);
        outPacket.encodeLong(0);
        outPacket.encodeByte(drop.getMoneyType());
        outPacket.encodeByte(false);
        outPacket.encodeByte(false); // bIsMegaCoin (head of a professor on it)

        byte enterType = dropEnterType.getVal();
        if (enterType != 2 && enterType < 5) {
            outPacket.encodePosition(tempPos);
            outPacket.encodeInt(delay);
        }
        outPacket.encodeByte(drop.isExplosiveDrop());
        outPacket.encodeByte(drop.hasRewardEffect());
        if (!drop.isMoney()) {
            if (expireTime == null) {
                expireTime = FileTime.fromType(FileTime.Type.MAX_TIME);
            }
            outPacket.encodeFT(expireTime);
        }
        outPacket.encodeByte(drop.canBePickedUpByPet() && canBePickedUpByPet); // former = general case, latter = specific to a single chr
        outPacket.encodeByte(unkBool);
        outPacket.encodeShort(fallingVY);
        outPacket.encodeByte(fadeInEffect);
        outPacket.encodeInt(collisionPickup);
        outPacket.encodeByte(ItemGrade.getHiddenGradeByVal(drop.getItemGrade()).getVal());
        outPacket.encodeByte(prepareCollisionPickUp);
        outPacket.encodeInt(0);
        outPacket.encodeInt(0);
        outPacket.encodeInt(0);
        outPacket.encodeInt(0);
        outPacket.encodeLong(Double.doubleToRawLongBits(1.0));

        return outPacket;
    }

    public static OutPacket dropLeaveField(int dropID, int charID, Position pickupPosition) {
        OutPacket outPacket = new OutPacket(OutHeader.DROP_LEAVE_FIELD);

        outPacket.encodeByte(DropLeaveType.CharPickup1.getVal());
        outPacket.encodeInt(dropID);
        outPacket.encodeInt(charID);
        outPacket.encodePosition(pickupPosition);

        return outPacket;
    }

    public static OutPacket dropExplodeField(int dropID) {
        return dropLeaveField(DropLeaveType.DelayedPickup, 0, dropID, (short) 0, 0, 0);
    }

    public static OutPacket dropLeaveField(DropLeaveType dropLeaveType, int pickupID, int dropID, short delay, int petID, int key) {
        OutPacket outPacket = new OutPacket(OutHeader.DROP_LEAVE_FIELD);

        outPacket.encodeByte(dropLeaveType.getVal());
        outPacket.encodeInt(dropID);

        switch(dropLeaveType) {
            case CharPickup1:
                throw new IllegalArgumentException("a pick-up by a character needs its position");
            case CharPickup2:
                outPacket.encodeInt(pickupID);
                break;
            case PetPickup:
                outPacket.encodeInt(pickupID);
                outPacket.encodeInt(petID);
                break;
            case DelayedPickup:
                outPacket.encodeInt(delay); // v271: 4 bytes (v265 2)
                break;
            case Absorb:
                outPacket.encodeInt(key);
                break;
        }

        return outPacket;
    }
}
