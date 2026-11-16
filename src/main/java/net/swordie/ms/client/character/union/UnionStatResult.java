package net.swordie.ms.client.character.union;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.OutPacket;

import java.util.List;

/** The v272 Legion stats window and its presets (UNION_STAT_RESULT, client 0x141a9eab0). */
public class UnionStatResult {

    /** The Info record's four optional members (client 0x1410cb1b0, kept at +0x68, +0xa8, +0xb8 and +0xc8). */
    private static final int OPTIONAL_MEMBERS = 4;
    /** Every MemberUpdate in the v272 logs carries rank -1; the client works the rank out from the level. */
    private static final int UNRANKED = -1;

    private final UnionStatResultType type;
    private int preset;
    private int value;
    private boolean artifactTab;
    private UnionStatPreset levels;
    private Union union;
    private Char chr;
    private UnionStatError error;

    private UnionStatResult(UnionStatResultType type) {
        this.type = type;
    }

    public static UnionStatResult save(int preset, UnionStatPreset levels) {
        UnionStatResult r = new UnionStatResult(UnionStatResultType.SAVE);
        r.preset = preset;
        r.levels = levels;
        return r;
    }

    public static UnionStatResult reset(int preset) {
        UnionStatResult r = new UnionStatResult(UnionStatResultType.RESET);
        r.preset = preset;
        return r;
    }

    public static UnionStatResult changePreset(int preset) {
        UnionStatResult r = new UnionStatResult(UnionStatResultType.CHANGE_PRESET);
        r.preset = preset;
        return r;
    }

    /** Opens the Legion window like UNION_RESULT's head: the tab, then the unclaimed raid coins. */
    public static UnionStatResult openWindow(boolean artifactTab, int unclaimedCoins) {
        UnionStatResult r = new UnionStatResult(UnionStatResultType.OPEN_WINDOW);
        r.artifactTab = artifactTab;
        r.value = unclaimedCoins;
        return r;
    }

    /** The whole Legion: active preset, Legion Points, the members with their rank and every preset's levels. */
    public static UnionStatResult info(Union union, Char chr, int legionPoints) {
        UnionStatResult r = new UnionStatResult(UnionStatResultType.INFO);
        r.union = union;
        r.chr = chr;
        r.value = legionPoints;
        return r;
    }

    public static UnionStatResult memberUpdate(Char chr) {
        UnionStatResult r = new UnionStatResult(UnionStatResultType.MEMBER_UPDATE);
        r.chr = chr;
        return r;
    }

    public static UnionStatResult error(UnionStatError error) {
        UnionStatResult r = new UnionStatResult(UnionStatResultType.ERROR);
        r.error = error;
        return r;
    }

    public void encode(OutPacket outPacket) {
        outPacket.encodeInt(type.getVal());
        switch (type) {
            case SAVE -> {
                outPacket.encodeInt(preset);
                levels.encodeLevels(outPacket);
            }
            case RESET, CHANGE_PRESET -> outPacket.encodeInt(preset);
            case OPEN_WINDOW -> {
                outPacket.encodeByte(artifactTab);
                outPacket.encodeInt(value);
            }
            case INFO -> encodeInfo(outPacket);
            case MEMBER_UPDATE -> chr.createUnionMember().encodeStatMember(outPacket, UNRANKED);
            case ERROR -> {
                outPacket.encodeInt(0); // the client reads this int and drops it
                outPacket.encodeInt(error.getCode());
            }
        }
    }

    private void encodeInfo(OutPacket outPacket) {
        outPacket.encodeInt(0);
        outPacket.encodeInt(union.getActivePreset());
        outPacket.encodeInt(value);
        List<Char> members = Union.liveMembers(union.getEligibleUnionChars(), chr);
        outPacket.encodeLong(members.size());
        for (Char member : members) {
            member.createUnionMember().encodeStatMember(outPacket, UnionMember.memberRankOf(member));
        }
        for (int i = 0; i < OPTIONAL_MEMBERS; i++) {
            outPacket.encodeByte(false);
        }
        outPacket.encodeLong(0); // event Legion Blocks: none on this server
        List<UnionStatPreset> presets = union.getStatPresets();
        outPacket.encodeLong(presets.size());
        for (UnionStatPreset statPreset : presets) {
            statPreset.encodeLevels(outPacket);
        }
    }
}
