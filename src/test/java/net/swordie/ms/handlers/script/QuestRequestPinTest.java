package net.swordie.ms.handlers.script;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.HeroicGiftRewards;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.constants.QuestCleanup;
import net.swordie.ms.constants.QuestConstants;
import net.swordie.ms.loaders.QuestData;
import net.swordie.ms.mockutil.EveryPath;
import net.swordie.ms.world.field.Field;
import org.junit.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

import static org.junit.Assert.assertEquals;

/**
 * Every quest request kind, for ordinary and special quests, through handleUserQuestRequest on stand-ins: each yes/no,
 * script name, transfer map (the same all through a run) and missing quest or map the stand-ins are asked for is tried both ways
 * (every path), and every call made goes into one digest. Pinned before the method was split.
 */
public class QuestRequestPinTest {

    private static final int PATHS_PER_REQUEST = 4096;
    private static final int NORMAL_QUEST = 1000;
    private static final int NPC = 9000;
    private static final int MIDNIGHT_REST_QUEST = 7707;
    private static final int TRANSFER_FIELD = 100000000;
    private static final int UNKNOWN_TYPE = 99;

    private static byte[] request(int type, int... ints) {
        ByteBuffer b = ByteBuffer.allocate(1 + 4 * ints.length).order(ByteOrder.LITTLE_ENDIAN);
        b.put((byte) type);
        for (int i : ints) {
            b.putInt(i);
        }
        return b.array();
    }

    private static List<byte[]> requests(int quest) {
        List<byte[]> all = new ArrayList<>();
        for (int type = 0; type <= 7; type++) {
            all.add(request(type, quest));
            all.add(request(type, quest, 0));
            all.add(request(type, quest, NPC));
            all.add(request(type, quest, NPC, 0x00100010, 2));
            all.add(request(type, quest, NPC, 0x00100010));
        }
        all.add(request(UNKNOWN_TYPE, quest, NPC));
        return all;
    }

    private static int first(Collection<Integer> ids) {
        return new TreeSet<>(ids).first();
    }

    @SuppressWarnings("unchecked")
    private static List<Integer> quests() throws Exception {
        var removed = QuestCleanup.class.getDeclaredField("REMOVED_QUESTS");
        removed.setAccessible(true);
        return List.of(0, NORMAL_QUEST, HeroicGiftRewards.acquisitionQuestId(), MIDNIGHT_REST_QUEST,
                first(QuestConstants.IGNORED_ACCEPT_QUESTS), first((Collection<Integer>) removed.get(null)));
    }

    @SuppressWarnings("unchecked")
    static String pin() throws Exception {
        Map<Integer, Integer>[] transferFields = new Map[1];
        EveryPath[] paths = new EveryPath[1];
        paths[0] = new EveryPath(invocation -> {
            String name = invocation.getMethod().getName();
            if (name.equals("getTransferFields")) {
                if (transferFields[0] == null) {
                    transferFields[0] = paths[0].decide()
                            ? Map.of(0, TRANSFER_FIELD, 1, TRANSFER_FIELD + 1) : Map.of();
                }
                return new HashMap<>(transferFields[0]);
            }
            Class<?> type = invocation.getMethod().getReturnType();
            if (name.equals("getQuestInfoById") || type == Field.class) {
                return paths[0].decide() ? null : paths[0].valueOf(type);
            }
            return EveryPath.USUAL;
        });
        Client client = Mockito.mock(Client.class, Mockito.withSettings().stubOnly().defaultAnswer(paths[0]));
        Char chr = (Char) paths[0].valueOf(Char.class);
        Mockito.doReturn(chr).when(client).getChr();
        var refusals = QuestHandler.class.getDeclaredField("lastRefusalAt");
        refusals.setAccessible(true);
        Map<?, ?> lastRefusalAt = (Map<?, ?>) refusals.get(null);
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        String dumpPath = System.getenv("QUEST_PIN_DUMP");
        StringBuilder dump = dumpPath == null ? null : new StringBuilder();
        int runs = 0;
        try (MockedStatic<QuestData> data = Mockito.mockStatic(QuestData.class, paths[0])) {
            for (int quest : quests()) {
                for (byte[] bytes : requests(quest)) {
                    runs += paths[0].explore(HexFormat.of().formatHex(bytes), PATHS_PER_REQUEST, () -> {
                        lastRefusalAt.clear();
                        transferFields[0] = null;
                    }, () -> QuestHandler.handleUserQuestRequest(client, new InPacket(bytes.clone())), digest, dump);
                }
            }
        }
        if (dumpPath != null) {
            Files.writeString(Path.of(dumpPath), dump);
        }
        return runs + " " + HexFormat.of().formatHex(digest.digest());
    }

    @Test
    public void everyRequestPathCallsAsBefore() throws Exception {
        assertEquals(PIN, pin());
    }

    private static final String PIN = "1254 7c1c09254bb2b117509ef765afdd4c5a42bfb7de75cd50b23c886db8dca638ad";
}
