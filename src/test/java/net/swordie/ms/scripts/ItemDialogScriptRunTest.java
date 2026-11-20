package net.swordie.ms.scripts;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.db.IdAssigner;
import net.swordie.ms.enums.ChatType;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.ext.ServerHooks;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.containerclasses.ItemInfo;
import net.swordie.ms.mockutil.MockUtil;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.LinkedList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static net.swordie.ms.connection.packet.PacketBytes.hex;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.spy;

/**
 * The Prototype Etherion and the Sol Erda selector on the real script engine: the item is taken only once the last
 * answer came, what it gives lands in the inventory or record, and the item effect follows the closing Say as in
 * GMS v272 (1118 use-items.txt).
 */
public class ItemDialogScriptRunTest {

    private static final int PROTOTYPE_ETHERION = 2832400;
    private static final int SOL_ERDA_SELECTOR = 2832439;
    private static final int SOL_ERDA = 2637338;
    private static final int ETHERION_RECORD = 600552;
    private static final int SLOT_MAX = 9999;
    private static final long SCRIPT_WAIT_SECONDS = 60;
    private static final long ANSWER_POLL_MS = 20;
    private static final String EFFECT_OPCODE = "EF 04";
    private static final String SCRIPT_MESSAGE_OPCODE = "AD 09";
    private static final String STAT_CHANGED_OPCODE = "A4 00";
    private static final String ITEM_USE_UNLOCK_OPCODE = "27 06";
    private static final String EXCL_REQUEST_OPCODE = "B1 00";

    private final List<OutPacket> sent = Collections.synchronizedList(new ArrayList<>());
    private String error;

    @Before
    public void setUp() {
        Item.setIdAssigner(mock(IdAssigner.class));
        register(PROTOTYPE_ETHERION);
        register(SOL_ERDA_SELECTOR);
        register(SOL_ERDA);
    }

    @After
    public void tearDown() {
        Item.setIdAssigner(null);
        ItemData.getItems().remove(PROTOTYPE_ETHERION);
        ItemData.getItems().remove(SOL_ERDA_SELECTOR);
        ItemData.getItems().remove(SOL_ERDA);
    }

    private static void register(int itemId) {
        ItemInfo ii = new ItemInfo();
        ii.setItemId(itemId);
        ii.setInvType(InvType.CONSUME);
        ii.setSlotMax(SLOT_MAX);
        ItemData.getItems().put(itemId, ii);
    }

    private Char holding(int itemId, int held) {
        Char chr = spy(MockUtil.createChar());
        doReturn(null).when(chr).getWorld();
        doNothing().when(chr).dispose();
        doAnswer(inv -> sent.add(inv.getArgument(0))).when(chr).write(any(OutPacket.class));
        doNothing().when(chr).chatMessage(any(ChatType.class), anyString());
        doNothing().when(chr).debugMessage(anyString());
        doNothing().when(chr).giveUseCharmExp(anyInt(), anyInt());
        chr.getConsumeInventory().setChr(chr);
        chr.setQuestManager(new QuestManager(chr));
        Item item = new Item();
        item.setItemId(itemId);
        item.setInvType(InvType.CONSUME);
        item.setQuantity(held);
        chr.getConsumeInventory().addItem(item);
        return chr;
    }

    /** Runs the item's script, giving the answers in order while it waits; null ends the dialog as the client's Esc. */
    private void use(Char chr, int itemId, Object... answers) throws InterruptedException {
        ScriptManagerImpl sm = new ScriptManagerImpl(chr);
        Deque<Object> left = new LinkedList<>();
        Collections.addAll(left, answers);
        CountDownLatch ended = new CountDownLatch(1);
        Object token = new Object();
        ServerHooks.Hooks hooks = new ServerHooks.Hooks() {
            @Override
            public Object onScriptStart(Char c) {
                return c == chr ? token : null;
            }

            @Override
            public void onScriptError(Char c, String name, ScriptType type, String message) {
                if (c == chr && error == null) {
                    error = name + ": " + message;
                }
            }

            @Override
            public void onScriptEnd(Object t) {
                if (t == token) {
                    ended.countDown();
                }
            }
        };
        ServerHooks.register(hooks);
        try {
            assertTrue(sm.startScript(itemId, 0, "consume_" + itemId, ScriptType.Item, null));
            long end = System.currentTimeMillis() + TimeUnit.SECONDS.toMillis(SCRIPT_WAIT_SECONDS);
            while (!ended.await(ANSWER_POLL_MS, TimeUnit.MILLISECONDS)) {
                assertTrue("the script did not end", System.currentTimeMillis() < end);
                ScriptInfo si = sm.getScriptInfoByType(ScriptType.Item);
                if (si != null && si.isWaiting() && si.getWaitCount() > answers.length - left.size()) {
                    si.addResponse(left.isEmpty() ? null : left.poll());
                }
            }
        } finally {
            ServerHooks.unregister(hooks);
        }
    }

    private List<String> kinds() {
        List<String> kinds = new ArrayList<>();
        synchronized (sent) {
            for (OutPacket packet : sent) {
                String h = hex(packet);
                kinds.add(h.startsWith(EFFECT_OPCODE) ? "effect" : h.startsWith(SCRIPT_MESSAGE_OPCODE) ? "dialog" : "other");
            }
        }
        return kinds;
    }

    /** The record as the character logged in with it (use-items.txt 12:23:02.326), Etherion 4 of 4. */
    private static void etherionRecord(Char chr) {
        Quest record = new Quest(ETHERION_RECORD, QuestStatus.Started);
        record.setQrValue("etr=4;totalEtr=4");
        chr.getQuestManager().getQuests().put(ETHERION_RECORD, record);
    }

    /** use-items.txt 12:23:31.637-12:23:34.017 */
    @Test
    public void etherionGoesIntoTheRecordAndItsEffectFollowsTheSay() throws InterruptedException {
        Char chr = holding(PROTOTYPE_ETHERION, 3);
        etherionRecord(chr);
        ScriptManagerImpl records = new ScriptManagerImpl(chr);

        use(chr, PROTOTYPE_ETHERION, 3, 1, 1);

        assertNull(error, error);
        assertEquals(0, chr.getConsumeInventory().getQuantity(PROTOTYPE_ETHERION));
        assertEquals("7", records.getQuestEx(ETHERION_RECORD, "etr"));
        assertEquals("7", records.getQuestEx(ETHERION_RECORD, "totalEtr"));
        List<String> kinds = kinds();
        assertEquals(List.of("dialog", "effect"), kinds.subList(kinds.size() - 2, kinds.size()));
        assertEquals(1, Collections.frequency(kinds, "effect"));
        assertEquals("EF 04 08 01 10 38 2B 00 FD FF FF FF 00 FF FF FF FF", hex(sent.get(sent.size() - 1)));
    }

    /** use-items.txt 12:23:31.680-12:23:35.068: answered once after the first dialog, no unlock after the Yes or Say. */
    @Test
    public void etherionUseIsAnsweredOnceRightAfterTheFirstDialog() throws InterruptedException {
        Char chr = holding(PROTOTYPE_ETHERION, 3);
        etherionRecord(chr);
        chr.awaitItemUseAnswer();

        use(chr, PROTOTYPE_ETHERION, 3, 1, 1);

        assertNull(error, error);
        List<String> unlocks = new ArrayList<>();
        synchronized (sent) {
            for (OutPacket packet : sent) {
                String h = hex(packet);
                if (h.startsWith(SCRIPT_MESSAGE_OPCODE)) {
                    unlocks.add("dialog");
                } else if (h.startsWith(STAT_CHANGED_OPCODE)) {
                    unlocks.add(h.startsWith(STAT_CHANGED_OPCODE + " 01") ? "stat excl" : "stat");
                } else if (h.startsWith(ITEM_USE_UNLOCK_OPCODE)) {
                    unlocks.add("item unlock");
                } else if (h.startsWith(EXCL_REQUEST_OPCODE)) {
                    unlocks.add("excl");
                }
            }
        }
        assertEquals(List.of("dialog", "stat excl", "item unlock", "dialog", "dialog"), unlocks);
    }

    @Test
    public void etherionClosedAtTheQuestionKeepsThem() throws InterruptedException {
        Char chr = holding(PROTOTYPE_ETHERION, 3);
        etherionRecord(chr);
        use(chr, PROTOTYPE_ETHERION, 3, null);

        assertEquals(3, chr.getConsumeInventory().getQuantity(PROTOTYPE_ETHERION));
        assertEquals("4", new ScriptManagerImpl(chr).getQuestEx(ETHERION_RECORD, "etr"));
    }

    /** use-items.txt 12:24:03.809-12:24:06.791: 3 coupons for 3 Sol Erda that expire in 7 days. */
    @Test
    public void solErdaGivenOnceClaimIsTyped() throws InterruptedException {
        Char chr = holding(SOL_ERDA_SELECTOR, 3);
        chr.getAvatarData().getCharacterStat().setLevel(260);
        use(chr, SOL_ERDA_SELECTOR, 1, 3, "Claim", 1);

        assertNull(error, error);
        assertEquals(0, chr.getConsumeInventory().getQuantity(SOL_ERDA_SELECTOR));
        assertEquals(3, chr.getConsumeInventory().getQuantity(SOL_ERDA));
        long days = TimeUnit.MILLISECONDS.toDays(chr.getConsumeInventory().getItemByItemID(SOL_ERDA).getDateExpire()
                .toMillis() - System.currentTimeMillis() + TimeUnit.MINUTES.toMillis(1));
        assertEquals(7, days);
        assertEquals("EF 04 08 02 37 38 2B 00 FD FF FF FF 00 1A 3E 28 00 03 00 00 00 00 FF FF FF FF",
                hex(sent.get(sent.size() - 1)));
    }

    /** 12:23:45.028-12:23:52.055: a misspelt word keeps the coupon. */
    @Test
    public void solErdaMisspeltKeepsTheCoupon() throws InterruptedException {
        Char chr = holding(SOL_ERDA_SELECTOR, 5);
        use(chr, SOL_ERDA_SELECTOR, 1, 1, "Claiom", 1);

        assertNull(error, error);
        assertEquals(5, chr.getConsumeInventory().getQuantity(SOL_ERDA_SELECTOR));
        assertEquals(0, chr.getConsumeInventory().getQuantity(SOL_ERDA));
    }
}
