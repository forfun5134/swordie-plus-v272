package net.swordie.ms.world.gach;

import net.swordie.ms.client.character.BroadcastMsg;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.constants.ItemConstants;
import net.swordie.ms.connection.packet.Effect;
import net.swordie.ms.connection.packet.GachaponDlg;
import net.swordie.ms.connection.packet.UserPacket;
import net.swordie.ms.enums.ChatType;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.StringData;
import net.swordie.ms.world.World;
import net.swordie.ms.util.container.Tuple;
import net.swordie.ms.constants.ServerFeatures;
import net.swordie.ms.world.gach.result.GachaponDlgType;
import net.swordie.ms.world.gach.result.GachaponOpenType;
import net.swordie.ms.world.gach.result.GachaponResult;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class GachaponManager {
    /** The item gain effect after a spin names one item: GMS shows 1 even for a stack of 5 (2213045). */
    private static final int SPIN_EFFECT_QUANTITY = 1;

    private Map<GachaponDlgType, List<Tuple<Item, Short>>> rewards = new HashMap<>();

    public GachaponManager() {
        rewards.put(GachaponDlgType.TOWN, new ArrayList<>());
        rewards.put(GachaponDlgType.NEBULITE, new ArrayList<>());
        rewards.put(GachaponDlgType.CHAIR, new ArrayList<>());
        rewards.put(GachaponDlgType.MOUNT, new ArrayList<>());
        rewards.put(GachaponDlgType.SPECIAL, new ArrayList<>());
    }

    public List<Tuple<Item, Short>> getRewards(GachaponDlgType dialog) {
        return rewards.get(dialog);
    }

    public void addItem(GachaponDlgType dialog, Item item, short quantity) {
        List<Tuple<Item, Short>> rewarded = rewards.get(dialog);
        if (rewarded == null) {
            return;
        }
        rewarded.add(new Tuple<>(item, quantity));
        rewards.put(dialog, rewarded);
    }

    public OutPacket encode(GachaponDlgType dlg) {
        return encode(dlg, 0);
    }

    /** The gachapon window of one dialog type, as an NPC opens it; the town gachapon shows the pool of that map's town. */
    public OutPacket encode(GachaponDlgType dlg, int fieldId) {
        return encode(GachaponOpenType.GIVEN_DIALOG, dlg, fieldId);
    }

    /** The window a used Gachapon Ticket opens: the client shows a tab for each ticket it holds. */
    public OutPacket encodeTicketWindow(int fieldId) {
        return encode(GachaponOpenType.HELD_TICKETS, GachaponDlgType.TOWN, fieldId);
    }

    private OutPacket encode(GachaponOpenType openType, GachaponDlgType dlg, int fieldId) {
        GachaponInfo info = GachaponConstants.getInfo(dlg, fieldId);
        if (info == null) {
            GachaponConstants.init();
            info = GachaponConstants.getInfo(dlg, fieldId);
        }
        List<String> messages = info != null ? info.getMessages() : new ArrayList<>();
        List<Integer> featured = info != null ? info.getFeaturedItems(GachaponConstants.FEATURED_ITEMS) : new ArrayList<>();
        return GachaponDlg.openGach(openType, dlg, messages, getRewards(dlg), featured);
    }

    /**
     * Gives a spin's reward for one ticket, in GMS v272's order: the item, the last reward and spin count records, the
     * gachapon effect, the result, the item gain effect, then the ticket.
     */
    public void spin(Char chr, GachaponDlgType dialog, Item ticket, GachaponInfo.GachItem pick) {
        if (pick == null) {
            chr.chatMessage(ChatType.Mob, "This gachapon has no rewards right now.");
            chr.write(GachaponDlg.gachResult(GachaponResult.ERROR));
            return;
        }
        int rewardId = pick.getItemID();
        short count = ItemConstants.isEquip(rewardId) ? 1 : pick.getCount();
        if (!chr.canHoldItem(rewardId, count)) {
            chr.chatMessage(ChatType.Mob, "Please make room in your inventory first.");
            chr.write(GachaponDlg.gachResult(GachaponResult.ERROR));
            return;
        }
        Item reward = ItemData.getItemDeepCopy(rewardId, true, ServerFeatures.forCharacter(chr));
        if (reward == null) {
            chr.chatMessage(ChatType.Mob, "This gachapon reward does not exist: " + rewardId);
            chr.write(GachaponDlg.gachResult(GachaponResult.ERROR));
            return;
        }
        reward.setQuantity(count);
        chr.addItemToInventory(reward.getInvType(), reward, false, true);
        recordSpin(chr, rewardId);
        chr.getField().broadcastPacket(UserPacket.setGachaponEffect(chr));
        chr.write(GachaponDlg.gachResult(GachaponResult.SUCCESS, reward, count));
        chr.write(UserPacket.effect(Effect.gainQuestItem(rewardId, SPIN_EFFECT_QUANTITY)));
        chr.consumeItem(ticket, 1, false);
        if (pick.isHotTime()) {
            announce(chr, ticket, reward);
        }
        addItem(dialog, reward, count);
    }

    /** The world message "<name> : got a(n) <item>" GMS shows for a prize of the featured row. */
    private static void announce(Char chr, Item ticket, Item reward) {
        World world = chr.getWorld();
        if (world == null) {
            return;
        }
        String source = Objects.toString(StringData.getItemStringById(ticket.getItemId()), "");
        world.broadcastPacket(WvsContext.broadcastMsg(BroadcastMsg.gachaponWinner(chr.getName() + " : got a(n)",
                chr.getChannel() - 1, 0, source, reward)));
    }

    /** GMS takes the last reward record off and sets it again, then counts the spin. */
    private static void recordSpin(Char chr, int rewardId) {
        QuestManager qm = chr.getQuestManager();
        Quest lastReward = qm.getQuestById(GachaponConstants.LAST_REWARD_RECORD);
        if (lastReward != null) {
            qm.removeQuest(lastReward);
        }
        lastReward = new Quest(GachaponConstants.LAST_REWARD_RECORD, QuestStatus.Started);
        lastReward.setQrValue(String.valueOf(rewardId));
        qm.addRecord(lastReward);

        Quest spins = qm.getQuestById(GachaponConstants.SPIN_COUNT_RECORD);
        if (spins == null) {
            spins = new Quest(GachaponConstants.SPIN_COUNT_RECORD, QuestStatus.Started);
            spins.setQrValue("1");
            qm.addRecord(spins);
        } else {
            spins.setQrValue(String.valueOf(parseCount(spins.getQRValue()) + 1));
            qm.sendRecord(spins);
        }
    }

    private static int parseCount(String value) {
        return value != null && value.matches("[0-9]{1,9}") ? Integer.parseInt(value) : 0;
    }
}
