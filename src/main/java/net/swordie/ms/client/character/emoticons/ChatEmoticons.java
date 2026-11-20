package net.swordie.ms.client.character.emoticons;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.constants.GameConstants;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntFunction;
import java.util.stream.Collectors;

/**
 * The chat emoticon groups a character has, kept in the server-only record
 * {@link GameConstants#CHAT_EMOTICON_GROUPS_QR} as group ids in tab order ("1008,1009,..."); favourites stay in the
 * emoticons table. A character without the record gets the default groups on its next login, one EMOTICON_RESULT
 * each, as GMS adds them on a character's first login (its CharacterData has none then, every later login has them).
 */
public final class ChatEmoticons {
    private static final Logger log = LogManager.getLogger();
    /** FILETIME of an emoticon that never expires: 1900-01-01, on every emoticon of every v272 GMS login */
    public static final long NO_EXPIRY = 94354848000000000L;
    /** the closing short of the CharacterData section: 40 in all 47 v272 GMS logins */
    static final short SECTION_END = 40;
    private static final String GROUP_SEPARATOR = ",";

    private ChatEmoticons() {
    }

    /** the character's groups in tab order; empty before it got the default ones */
    public static List<Integer> groups(Char chr) {
        String rec = chr.getQuestManager().getHiddenRecord(GameConstants.CHAT_EMOTICON_GROUPS_QR);
        List<Integer> groups = new ArrayList<>();
        if (rec == null || rec.isBlank()) {
            return groups;
        }
        for (String s : rec.split(GROUP_SEPARATOR)) {
            try {
                groups.add(Integer.parseInt(s.trim()));
            } catch (NumberFormatException e) {
                log.error("Character {} has a bad chat emoticon group record: {}", chr.getId(), rec);
                return groups;
            }
        }
        return groups;
    }

    private static void setGroups(Char chr, List<Integer> groups) {
        chr.getQuestManager().setHiddenRecord(GameConstants.CHAT_EMOTICON_GROUPS_QR,
                groups.stream().map(String::valueOf).collect(Collectors.joining(GROUP_SEPARATOR)));
    }

    /** The CharacterData section (272 reader 0x1407d0e30): the emoticons of the character's groups and its tabs. */
    public static void encodeCharData(Char chr, OutPacket out) {
        List<Integer> groups = groups(chr);
        Map<Integer, Integer> favourites = new HashMap<>();
        if (!groups.isEmpty()) {
            for (Emoticon e : chr.getEmoticons()) {
                favourites.put(e.getEmoticonId(), e.getPosition());
            }
        }
        encodeSection(out, groups, ChatEmoticonData::emoticons, favourites);
    }

    static void encodeSection(OutPacket out, List<Integer> groups, IntFunction<List<Integer>> emoticonsOf,
                              Map<Integer, Integer> favourites) {
        List<Integer> ids = new ArrayList<>();
        for (int group : groups) {
            ids.addAll(emoticonsOf.apply(group));
        }
        out.encodeInt(ids.size());
        for (int id : ids) {
            out.encodeInt(id);
            encodeRecord(out, id, favourites.getOrDefault(id, 0));
        }
        out.encodeInt(groups.size());
        for (int i = 0; i < groups.size(); i++) {
            out.encodeShort(i + 1);
            out.encodeInt(groups.get(i));
        }
        out.encodeShort(SECTION_END);
    }

    /** One emoticon: id, expiry, favourites slot (0 = not a favourite; EMOTICON_RESULT 5 sets it, 6 clears it) */
    public static void encodeRecord(OutPacket out, int id, int favouriteSlot) {
        out.encodeInt(id);
        out.encodeLong(NO_EXPIRY);
        out.encodeShort(favouriteSlot);
    }

    /** At login: a character without its groups gets the default ones, each in the next tab. */
    public static void grantDefaults(Char chr) {
        if (chr.getQuestManager().getHiddenRecord(GameConstants.CHAT_EMOTICON_GROUPS_QR) != null) {
            return;
        }
        List<Integer> defaults = ChatEmoticonData.defaultGroups();
        if (defaults.isEmpty()) {
            return;
        }
        for (int i = 0; i < defaults.size(); i++) {
            int group = defaults.get(i);
            chr.write(WvsContext.emoticonResult(EmoticonResult.addGroup(i + 1, group, ChatEmoticonData.emoticons(group))));
        }
        setGroups(chr, defaults);
    }

    /** whether the character may chat with this emoticon: one of its groups' (the default groups always count) */
    public static boolean owns(Char chr, int emoticonId) {
        int group = ChatEmoticonData.groupOf(emoticonId);
        if (!ChatEmoticonData.emoticons(group).contains(emoticonId)) {
            return false;
        }
        return ChatEmoticonData.defaultGroups().contains(group) || groups(chr).contains(group);
    }
}
