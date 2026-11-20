package net.swordie.ms.client.character.emoticons;

import net.swordie.ms.ServerConstants;
import net.swordie.ms.jwzlib.WzFile;
import net.swordie.ms.jwzlib.WzObject;
import net.swordie.ms.jwzlib.WzProperty;
import net.swordie.ms.util.Util;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** UI.wz ChatEmoticon.img/Emoticon: the chat emoticon groups, their emoticon ids and the groups every character has. */
public final class ChatEmoticonData {
    private static final Logger log = LogManager.getLogger();
    /** the desc of the groups GMS gives every character: in v272 the 9 groups and 62 emoticons of every GMS login */
    static final String DEFAULT_GROUP_DESC_SUFFIX = "(Default)";
    /** an emoticon id is its group * 10000 + its number (272 0x1460a2a70 sub-type 4 divides the id by 10000) */
    public static final int GROUP_ID_FACTOR = 10_000;

    private record Data(Map<Integer, List<Integer>> groups, List<Integer> defaultGroups) {
    }

    private static volatile Data data;

    private ChatEmoticonData() {
    }

    private static Data data() {
        if (data == null) {
            synchronized (ChatEmoticonData.class) {
                if (data == null) {
                    Data loaded = new Data(Map.of(), List.of());
                    try {
                        WzObject<?, ?> root = new WzFile(ServerConstants.WZ_DIR + "/UI.wz")
                                .getChildByPath("ChatEmoticon.img/Emoticon");
                        if (root == null) {
                            log.warn("UI.wz has no ChatEmoticon.img/Emoticon: characters get no chat emoticons");
                        } else {
                            loaded = load(root);
                        }
                    } catch (RuntimeException e) {
                        log.error("Could not read UI.wz ChatEmoticon.img", e);
                    }
                    data = loaded;
                }
            }
        }
        return data;
    }

    private static Data load(WzObject<?, ?> root) {
        Map<Integer, List<Integer>> groups = new TreeMap<>();
        List<Integer> defaults = new ArrayList<>();
        for (WzObject<?, ?> g : root) {
            if (!Util.isNumber(g.getName())) {
                continue;
            }
            int group = Integer.parseInt(g.getName());
            List<Integer> ids = new ArrayList<>();
            for (WzObject<?, ?> e : g) {
                if (Util.isNumber(e.getName())) {
                    ids.add(Integer.parseInt(e.getName()));
                }
            }
            Collections.sort(ids);
            groups.put(group, List.copyOf(ids));
            if (g.getChild("desc") instanceof WzProperty<?> desc && desc.getValue() != null
                    && String.valueOf(desc.getValue()).trim().endsWith(DEFAULT_GROUP_DESC_SUFFIX)) {
                defaults.add(group);
            }
        }
        Collections.sort(defaults);
        return new Data(Collections.unmodifiableMap(groups), List.copyOf(defaults));
    }

    /** group -> its emoticon ids, ascending */
    public static Map<Integer, List<Integer>> groups() {
        return data().groups();
    }

    /** the emoticon ids of a group, ascending; empty for an unknown group */
    public static List<Integer> emoticons(int group) {
        return data().groups().getOrDefault(group, List.of());
    }

    /** the groups every character has, in the tab order GMS gives them (ascending) */
    public static List<Integer> defaultGroups() {
        return data().defaultGroups();
    }

    public static int groupOf(int emoticonId) {
        return emoticonId / GROUP_ID_FACTOR;
    }
}
