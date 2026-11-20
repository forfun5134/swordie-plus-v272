package net.swordie.ms.client.character.emoticons;

import net.swordie.ms.connection.OutPacket;

import java.util.List;

/** EMOTICON_RESULT (272 0x1460a2a70): a byte sub-type, then what that sub-type carries. */
public class EmoticonResult {
    private static final int SHORTCUT_LENGTH = 20;

    private final EmoticonType type;
    private int emoticonId;
    private int fromPos;
    private int toPos;
    private String shortcut = "";
    private int group;
    private List<Integer> emoticonIds = List.of();

    private EmoticonResult(EmoticonType type) {
        this.type = type;
    }

    /** A group's emoticons, never expiring and no favourites, in tab slot {@code slot}. */
    public static EmoticonResult addGroup(int slot, int group, List<Integer> emoticonIds) {
        EmoticonResult r = new EmoticonResult(EmoticonType.AddGroup);
        r.toPos = slot;
        r.group = group;
        r.emoticonIds = List.copyOf(emoticonIds);
        return r;
    }

    public static EmoticonResult of(EmoticonType type, int emoticonId, int fromPos, int toPos, String shortcut) {
        if (type == EmoticonType.AddGroup) {
            throw new IllegalArgumentException("a group goes out with addGroup");
        }
        EmoticonResult r = new EmoticonResult(type);
        r.emoticonId = emoticonId;
        r.fromPos = fromPos;
        r.toPos = toPos;
        r.shortcut = shortcut == null ? "" : shortcut;
        return r;
    }

    public void encode(OutPacket outPacket) {
        outPacket.encodeByte(type.getVal());
        switch (type) {
            case AddGroup:
                outPacket.encodeShort(toPos);
                outPacket.encodeInt(group);
                outPacket.encodeInt(emoticonIds.size());
                for (int id : emoticonIds) {
                    ChatEmoticons.encodeRecord(outPacket, id, 0);
                }
                break;
            case MoveEmoticonGroup:
            case MoveEmoticon:
            case MoveEmoticonShortcut:
                outPacket.encodeShort(fromPos);
                outPacket.encodeShort(toPos);
                break;
            case Unk2:
            case Unk3:
            case Unk4:
                outPacket.encodeShort(0);
                break;
            case AddEmoticon:
                outPacket.encodeInt(emoticonId);
                outPacket.encodeShort(toPos);
                break;
            case RemoveEmoticon:
                outPacket.encodeInt(emoticonId);
                break;
            case AddEmoticonShortcut:
                outPacket.encodeShort(toPos);
                outPacket.encodeInt(emoticonId);
                outPacket.encodeString(shortcut, SHORTCUT_LENGTH);
                outPacket.encodeByte(0);
                break;
            case RemoveEmoticonShortcut:
                outPacket.encodeShort(fromPos);
                break;
        }
    }
}
