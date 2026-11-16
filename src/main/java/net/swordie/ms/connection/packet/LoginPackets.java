package net.swordie.ms.connection.packet;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.handlers.header.OutHeader;

import java.time.ZonedDateTime;

/** The small records GMS sends with a login's field data, written from the character's and the clock's state. */
public final class LoginPackets {
    private static final int NONE = 0;
    private static final int MENTORING_RECORD = 0x11;
    private static final int MENTORING_BODY_BYTES = 14;
    private static final double ANNUAL_EVENT_RATE = 1.0;
    private static final int ANNUAL_EVENT_FLAGS = 4;
    /** The event object GMS switches off at every login. */
    private static final int LOGIN_EVENT_OBJECT = 0x7A4FA;

    private LoginPackets() {
    }

    public static OutPacket authMessage() {
        OutPacket out = new OutPacket(OutHeader.AUTH_MESSAGE);
        out.encodeInt(NONE);
        out.encodeShort(NONE);
        return out;
    }

    /** The client's clock: day of the week (1 = Monday) and hour. */
    public static OutPacket hourChanged(ZonedDateTime now) {
        OutPacket out = new OutPacket(OutHeader.HOUR_CHANGED);
        out.encodeShort(now.getDayOfWeek().getValue());
        out.encodeShort(now.getHour());
        return out;
    }

    public static OutPacket questClear() {
        return new OutPacket(OutHeader.SET_QUEST_CLEAR);
    }

    public static OutPacket tamingMobInfo(Char chr) {
        OutPacket out = new OutPacket(OutHeader.SET_TAMING_MOB_INFO);
        out.encodeInt(chr.getId());
        out.encodeInt(Math.max(1, chr.getTamingMobLevel()));
        out.encodeInt(chr.getTamingMobExp());
        out.encodeInt(chr.getTamingMobFatigue());
        out.encodeByte(NONE);
        return out;
    }

    public static OutPacket skillSequenceBuffs() {
        OutPacket out = new OutPacket(OutHeader.SKILL_SEQUENCE_BUFFS);
        out.encodeInt(NONE);
        out.encodeShort(NONE);
        return out;
    }

    public static OutPacket claimServerAvailableTime() {
        OutPacket out = new OutPacket(OutHeader.SET_CLAIM_SVR_AVAILABLE_TIME);
        out.encodeShort(NONE);
        return out;
    }

    public static OutPacket claimServerStatus() {
        OutPacket out = new OutPacket(OutHeader.CLAIM_SVR_STATUS_CHANGED);
        out.encodeByte(NONE);
        return out;
    }

    /** A character that hasn't made its story choice yet has no mentoring link. */
    public static OutPacket mentoring() {
        OutPacket out = new OutPacket(OutHeader.MENTORING);
        out.encodeByte(MENTORING_RECORD);
        for (int i = 0; i < MENTORING_BODY_BYTES; i++) {
            out.encodeByte(NONE);
        }
        return out;
    }

    public static OutPacket fieldFlag(boolean on) {
        OutPacket out = new OutPacket(OutHeader.UNK_871);
        out.encodeByte(on);
        return out;
    }

    public static OutPacket fieldTagVisibleInit() {
        OutPacket out = new OutPacket(OutHeader.FIELD_TAG_VISIBLE_INIT);
        out.encodeByte(false);
        out.encodeInt(NONE);
        return out;
    }

    public static OutPacket userLocalIntListOff() {
        OutPacket out = new OutPacket(OutHeader.USER_LOCAL_INT_LIST);
        out.encodeByte(false);
        return out;
    }

    public static OutPacket userLocalIntListsOff() {
        OutPacket out = new OutPacket(OutHeader.USER_LOCAL_INT_LISTS);
        out.encodeByte(false);
        return out;
    }

    public static OutPacket monsterDebuffMarkOff() {
        OutPacket out = new OutPacket(OutHeader.SET_MONSTER_DEBUFF_MARK);
        out.encodeByte(false);
        return out;
    }

    /** The map's annual event record with no event running (no image, rate 1.0). */
    public static OutPacket annualEventNone() {
        OutPacket out = new OutPacket(OutHeader.FIELD_ANNUAL_EVENT_INFO);
        out.encodeByte(false);
        out.encodeInt(NONE);
        out.encodeInt(NONE);
        out.encodeInt(NONE);
        out.encodeString("");
        out.encodeInt(NONE);
        out.encodeInt(NONE);
        out.encodeByte(false);
        out.encodeDouble(ANNUAL_EVENT_RATE);
        for (int i = 0; i < ANNUAL_EVENT_FLAGS; i++) {
            out.encodeByte(false);
        }
        return out;
    }

    public static OutPacket eventObjectState(int eventObject, boolean on) {
        OutPacket out = new OutPacket(OutHeader.EVENT_OBJECT_STATE);
        out.encodeInt(eventObject);
        out.encodeByte(on);
        out.encodeInt(NONE);
        return out;
    }

    public static OutPacket loginEventObjectOff() {
        return eventObjectState(LOGIN_EVENT_OBJECT, false);
    }

    /** The character's common id pair: its id and no second value. */
    public static OutPacket userCommonIdPair(Char chr) {
        return userCommonIdPair(chr.getId());
    }

    static OutPacket userCommonIdPair(int charId) {
        OutPacket out = new OutPacket(OutHeader.USER_COMMON_ID_PAIR);
        out.encodeInt(charId);
        out.encodeInt(NONE);
        out.encodeInt(NONE);
        return out;
    }

    public static OutPacket potionDiscountRate(int percent) {
        OutPacket out = new OutPacket(OutHeader.SET_POTION_DISCOUNT_RATE);
        out.encodeByte(percent);
        return out;
    }

    public static OutPacket isUniverse(boolean universe) {
        OutPacket out = new OutPacket(OutHeader.IS_UNIVERSE);
        out.encodeByte(universe);
        return out;
    }

    public static OutPacket buyEquipExt() {
        return new OutPacket(OutHeader.SET_BUY_EQUIP_EXT);
    }
}
