package net.swordie.ms.client.character.union;

import net.swordie.ms.client.Account;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.constants.JobConstants;
import net.swordie.ms.loaders.EtcData;
import net.swordie.orm.dao.CharDao;
import net.swordie.orm.dao.SworDaoFactory;

/**
 * @author a bakery of packets
 */
public class UnionMember {

    private static final CharDao charDao = (CharDao) SworDaoFactory.getByClass(Char.class);

    // GMS v265 (maplestorywiki): 25 ranks to Supreme V; the next rank needs 500 more total level; no coin cost since
    // the Crown update
    public static final int[] attackerCount = {9, 10, 11, 12, 13, 18, 19, 20, 21, 22, 27, 28, 29, 30, 31, 36, 37, 38, 39, 40,
            41, 42, 43, 44, 45};
    public static final int[] reqLev = {1000, 1500, 2000, 2500, 3000, 3500, 4000, 4500, 5000, 5500, 6000, 6500, 7000, 7500,
            8000, 8500, 9000, 9500, 10000, 10500, 11000, 11500, 12000, 12500};
    public static final int[] reqCoin = new int[24];
    public static final String[] ranks = {
        "Nameless Legion I", "Nameless Legion II", "Nameless Legion III", "Nameless Legion IV", "Nameless Legion V",
        "Renowned Legion I", "Renowned Legion II", "Renowned Legion III", "Renowned Legion IV", "Renowned Legion V",
        "Heroic Legion I", "Heroic Legion II", "Heroic Legion III", "Heroic Legion IV", "Heroic Legion V",
        "Legendary Legion I", "Legendary Legion II", "Legendary Legion III", "Legendary Legion IV", "Legendary Legion V",
        "Supreme Legion I", "Supreme Legion II", "Supreme Legion III", "Supreme Legion IV", "Supreme Legion V"
    };

    /** Etc.wz mapleUnion.img/memberRank/basic and /zero: the level each member rank starts at */
    private static final int[] MEMBER_RANK_LEVELS = {60, 100, 140, 200, 250};
    private static final int[] ZERO_MEMBER_RANK_LEVELS = {130, 160, 180, 200, 250};
    public static final String[] MEMBER_RANK_NAMES = {"B", "A", "S", "SS", "SSS"};

    private long id;

    private Char chr;

    public static final int NORMAL_TYPE = 1;
    public static final int MOBILE_TYPE = 2;

    private int type; // 1 = normal, 2 = mobile, 3 = lab
    private String mobileName = "";
    private int gridPos;
    private int gridRotation;
    private int charId;

    public UnionMember() {
    }

    public UnionMember(int type, Char chr, String mobileName) {
        this();
        this.type = type;
        this.chr = chr;
        this.mobileName = mobileName;
        this.charId = chr.getId();
        gridPos = -1;
    }

    public static void setCharGridPos(InPacket inPacket, int preset, Account account) {
        int type = inPacket.decodeInt(); // type
        int charID = inPacket.decodeInt(); // charID
        inPacket.decodeInt(); // level
        inPacket.decodeInt(); // job
        inPacket.decodeInt(); // sub job
        int rotation = inPacket.decodeInt(); // Unknown
        int grid = inPacket.decodeInt(); // grid pos
        inPacket.decodeInt(); // chuc
        inPacket.decodeLong(); // combat power
        inPacket.decodeString(); // char name
        if (type == MOBILE_TYPE) {
            inPacket.decodeString(); // mobile name
        }

        Char chr = account.getCharById(charID);
        if (chr == null) {
            return;
        }
        Union union = account.getUnion();
        if (union.isEligibleUnionChar(chr)) {
            union.setCharPosForPreset(preset, chr, rotation, grid);
        }
    }

    public void encode(OutPacket outPacket) {
        encode(outPacket, false);
    }

    public void encode(OutPacket outPacket, boolean forEligible) {
        outPacket.encodeInt(getType());
        outPacket.encodeInt(getCharId());
        outPacket.encodeInt(getLevel());
        outPacket.encodeInt(getJob());
        outPacket.encodeInt(getSubJob());
        outPacket.encodeInt(getGridRotation());
        outPacket.encodeInt(forEligible ? -1 : getGridPos());
        outPacket.encodeInt(getChuc());
        outPacket.encodeLong(chr == null ? 0 : chr.getCombatPower());
        outPacket.encodeString(chr == null ? "" : getCharacterName());
        if (getType() == MOBILE_TYPE) {
            outPacket.encodeString(getMobileName());
        }
    }

    /**
     * The v272 Legion stat member record (client 0x1410ca170): no rotation or grid position any more, the type and the
     * member rank after the name.
     */
    public void encodeStatMember(OutPacket outPacket, int memberRank) {
        outPacket.encodeInt(getCharId());
        outPacket.encodeInt(getLevel());
        outPacket.encodeInt(getJob());
        outPacket.encodeInt(getSubJob());
        outPacket.encodeInt(getChuc());
        outPacket.encodeLong(chr.getCombatPower());
        outPacket.encodeString(getCharacterName());
        outPacket.encodeInt(getType());
        outPacket.encodeInt(memberRank);
        if (getType() == MOBILE_TYPE) {
            outPacket.encodeString(getMobileName());
        }
    }

    public int getType() {
        return type;
    }

    public void setType(int type) {
        this.type = type;
    }

    public Char getChr() {
        return chr;
    }

    /**
     * Points this member at the live character (the one being played), so its level is current.
     */
    public void setChr(Char chr) {
        if (chr != null) {
            this.chr = chr;
            this.charId = chr.getId();
        }
    }

    public int getLevel() {
        return chr.getLevel();
    }

    public int getJob() {
        return chr.getJob();
    }

    public int getSubJob() {
        return chr.getSubJob();
    }

    public int getChuc() {
        return chr.getTotalChuc();
    }

    public String getCharacterName() {
        return chr.getName();
    }

    public String getMobileName() {
        return mobileName;
    }

    public int getGridPos() {
        return gridPos;
    }

    public void setGridPos(int gridPos) {
        this.gridPos = gridPos;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public void setGridRotation(int gridRotation) {
        this.gridRotation = gridRotation;
    }

    public int getGridRotation() {
        return gridRotation;
    }

    public int getCharId() {
        if (chr != null) {
            return chr.getId();
        }
        return charId;
    }

    public void setCharId(int charId) {
        if (charId != 0) {
            chr = charDao.getById(charId);
        }
        this.charId = charId;
    }

    public int getMemberBonusSkill() {
        if (chr == null) {
            return 0;
        }

        // A job with no Legion member skill (Beginner after a rebirth) has none; don't let the null break the login
        Integer skillId = EtcData.getUnionMemberSkillIDByJob(chr.getJob());
        return skillId == null ? 0 : skillId;
    }

    public int getMemberRank() { // Ignoring Lab/Mobile
        return memberRankOf(chr);
    }

    /** Etc.wz mapleUnion/memberRank basic and zero: -1 below Lv. 60 (Zero 130), 0 (B) to 4 (SSS). */
    public static int memberRankOf(Char chr) {
        return memberRankOfLevel(chr.getLevel(), JobConstants.isZero(chr.getJob()));
    }

    /** @return the member rank of a level, -1 below rank B */
    public static int memberRankOfLevel(int level, boolean zero) {
        int[] levels = zero ? ZERO_MEMBER_RANK_LEVELS : MEMBER_RANK_LEVELS;
        int rank = -1;
        while (rank + 1 < levels.length && level >= levels[rank + 1]) {
            rank++;
        }
        return rank;
    }

    /** @return the level a member rank (0 B to 4 SSS) starts at */
    public static int levelOfMemberRank(int rank, boolean zero) {
        return (zero ? ZERO_MEMBER_RANK_LEVELS : MEMBER_RANK_LEVELS)[rank];
    }

    public int getBonusSkillLv() {
        return getMemberRank() + 1;
    }

    public boolean hasChr() {
        return chr != null;
    }
}
