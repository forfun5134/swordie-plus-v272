package net.swordie.ms.client.party;

import java.util.Arrays;

/** The client's answer to a party invite or join request (PARTY_RESULT in: type, answer int, party id int). */
public enum PartyAnswer {
    SHOWN(0),
    BLOCKED(1),
    BUSY(2),
    ALREADY_INVITED(3),
    DECLINED(4),
    ACCEPTED(5);

    /** Reply types: to an invite dialog (types 4 and 8 of PARTY_RESULT out) and to a join request (type 5). */
    public static final int REPLY_INVITE = 47;
    public static final int REPLY_JOIN_REQUEST = 48;
    public static final int REPLY_APPLY = 49;

    private final int val;

    PartyAnswer(int val) {
        this.val = val;
    }

    public int getVal() {
        return val;
    }

    public static PartyAnswer fromVal(int val) {
        return Arrays.stream(values()).filter(a -> a.val == val).findFirst().orElse(null);
    }

    public static boolean isReplyType(int type) {
        return type >= REPLY_INVITE && type <= REPLY_APPLY;
    }
}
