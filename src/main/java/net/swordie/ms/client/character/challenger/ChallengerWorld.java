package net.swordie.ms.client.character.challenger;

import java.time.DayOfWeek;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.LinkedHashMap;
import net.swordie.ms.client.character.BroadcastMsg;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.client.character.BurningModule;
import net.swordie.ms.client.character.BurningWindows;
import net.swordie.ms.Server;
import net.swordie.ms.client.Account;
import net.swordie.ms.client.User;
import net.swordie.ms.client.character.AccountLedger;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.EventGifts;
import net.swordie.ms.client.character.SwordieCoinRewards;
import net.swordie.ms.client.character.items.Inventory;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.modules.InventoryModule;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.ms.constants.FeatureValues;
import net.swordie.ms.scripts.ScriptType;
import net.swordie.ms.constants.ServerFeatures;
import net.swordie.ms.loaders.DataTable;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.util.FileTime;
import net.swordie.ms.util.ResetClock;
import net.swordie.ms.world.World;
import net.swordie.ms.world.WorldType;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/** A Challenger World (setting challenger_world): its type's rules plus the season's limits and gifts. */
public final class ChallengerWorld {
    private static final int BEGINNER_CHALLENGER = 80000545;
    private static final int QUANAH_WORLD = 80010573;
    /**
     * The tier passives by the window's tier value (Etc.wz UIEvent.img skillData 2506Challengers*): 0 beginner,
     * 1 bronze … 5 emerald, and 6 for Sapphire, Diamond, Master and Challenger, which share 80000892 (String.wz).
     */
    private static final int BRONZE_CHALLENGER = 80000887;
    private static final int SILVER_CHALLENGER = 80000888;
    private static final int GOLD_CHALLENGER = 80000889;
    private static final int PLATINUM_CHALLENGER = 80000890;
    private static final int EMERALD_CHALLENGER = 80000891;
    private static final int HIGH_CHALLENGER = 80000892;
    private static final int[] CHALLENGER_SKILLS = {BEGINNER_CHALLENGER, BRONZE_CHALLENGER, SILVER_CHALLENGER,
            GOLD_CHALLENGER, PLATINUM_CHALLENGER, EMERALD_CHALLENGER, HIGH_CHALLENGER};
    /** The Challenger Shop opened by the window's shop button and Event List 100/7. */
    static final int CHALLENGER_SHOP = 9063968;
    public static final int WINDOW = 1799;
    private static final int BUTTON_CREATION_GIFT = 1801;
    private static final int BUTTON_SHOP = 2030;
    private static final int BUTTON_WEEKLY_PASS = 9000;
    private static final int BUTTON_WEEKLY_CLAIM = 9001;
    /** The Challenger World window's weekly missions (UI.wz 2606Challengers weeklyMission). */
    static final int WORLD_RECORD = 600535;
    static final int WEEKLY_HUNT_RECORD = 506011;
    static final int WEEKLY_PARK_RECORD = 506012;
    static final int WEEKLY_DAILY_RECORD = 506013;
    static final int WEEKLY_REWARD_COINS = 1500;
    static final int HUNT_GOAL = 5000;
    static final int PARK_GOAL = 6;
    static final int DAILY_GOAL = 12;
    private static final DateTimeFormatter WEEK =
            DateTimeFormatter.ofPattern("yy/MM/dd");

    private static final Logger log = LogManager.getLogger(ChallengerWorld.class);

    static final String LEDGER_KIND = "challenger";
    static final String LOCK_KEY = "lock";
    static final String GIFT_KEY = "creation_gift";
    /** GMS's creation perks: a total of 5 claims per account across Challenger Worlds. */
    static final int MAX_CREATION_GIFTS = 5;
    /** The creation perk expands each of the four tabs to this many slots. */
    static final int CREATION_SLOTS = 64;
    static final String TERA_GIFT_KEY = "tera_gift";
    static final int TERA_GIFT_RECORD = 102231;
    static final String TERA_GIFT_DONE_KEY = "reward";
    static final String TERA_GIFT_DONE = "1";
    /** "Claim Creation Reward": its start script gives the creation gift when the player clicks it. */
    static final int CREATION_GIFT_QUEST = 16938;
    static final int LOCK_INTERACTIVE = 1;
    static final int LOCK_HEROIC = 2;

    /** What a Challenger World turns off. */
    public enum Content {
        LEGION("The Legion"),
        LINK_TRANSFER("Link skill transfer"),
        MONSTER_COLLECTION("The Monster Collection"),
        SLOT_EXPANSION("Character slot and storage expansion");

        private final String label;

        Content(String label) {
            this.label = label;
        }
    }

    /** How a claim of the Tera Burning gift ended. */
    public enum TeraGiftClaim {
        GIVEN, NOT_TERA, CLAIMED, NO_ROOM, FAILED
    }

    record Gift(String kind, boolean interactiveOnly, int item, int count, String note) {
    }

    private static final Supplier<Set<Integer>> CASH_BLOCKS = DataTable.cached("challenger-cash-blocks",
            t -> t.rows().stream().map(r -> r.i("item")).collect(Collectors.toUnmodifiableSet()));

    private static final Supplier<List<Gift>> GIFTS = DataTable.cached("challenger-gifts", t -> {
        List<Gift> list = new ArrayList<>();
        for (DataTable.Row r : t.rows()) {
            list.add(new Gift(r.str("kind").trim(), r.b("interactive_only"), r.i("item"), r.i("count"),
                    r.str("note").trim()));
        }
        return List.copyOf(list);
    });

    private static AccountLedger ledger = AccountLedger.DATABASE;

    private ChallengerWorld() {
    }

    static synchronized AccountLedger useLedger(AccountLedger next) {
        AccountLedger old = ledger;
        ledger = next;
        return old;
    }

    public static boolean isChallenger(FeatureValues settings) {
        return settings != null && settings.on(ServerFeatures.Feature.CHALLENGER_WORLD);
    }

    public static boolean isChallenger(Char chr) {
        return chr != null && chr.getAccount() != null && isChallenger(ServerFeatures.forCharacter(chr));
    }

    public static void syncWorldPassive(Char chr) {
        syncWorldPassive(chr, false);
    }

    /** A tier was reached in the field: the same sync, with the client told which skills changed. */
    public static void syncWorldPassiveAndSend(Char chr) {
        syncWorldPassive(chr, true);
    }

    /**
     * Gives the character the passive of its Challenger World tier and takes the other tiers' passives away. Before
     * SET_FIELD this is silent: the initial character packet carries the skills.
     */
    private static void syncWorldPassive(Char chr, boolean send) {
        if (chr.getWorld() == null) {
            return;
        }
        boolean quanah = chr.getWorld().getWorldId() == WorldId.Quanah;
        int wanted = 0;
        if (!quanah && isChallenger(chr)) {
            int reached = ChallengerMissions.reachedTier(chr);
            // a points record that cannot be read keeps the passive the character already holds
            wanted = reached < 0 ? heldTierSkill(chr) : tierSkill(reached);
        }
        List<Skill> changed = new ArrayList<>();
        for (int skillId : CHALLENGER_SKILLS) {
            if (skillId != wanted) {
                removeSkill(chr, skillId, changed);
            }
        }
        if (wanted != 0) {
            addSkill(chr, wanted, changed);
        }
        if (quanah) {
            addSkill(chr, QUANAH_WORLD, changed);
        } else {
            removeSkill(chr, QUANAH_WORLD, changed);
        }
        if (send && !changed.isEmpty() && chr.getField() != null) {
            chr.write(WvsContext.changeSkillRecordResult(changed));
        }
    }

    /** @return the passive of a reached tier (0 beginner … 9 challenger) */
    static int tierSkill(int reached) {
        return CHALLENGER_SKILLS[Math.min(Math.max(0, reached), CHALLENGER_SKILLS.length - 1)];
    }

    /** @return the tier passive the character already holds, or the beginner one */
    private static int heldTierSkill(Char chr) {
        for (int skillId : CHALLENGER_SKILLS) {
            if (chr.hasSkill(skillId)) {
                return skillId;
            }
        }
        return BEGINNER_CHALLENGER;
    }

    private static void addSkill(Char chr, int skillId, List<Skill> changed) {
        if (chr.hasSkill(skillId)) {
            return;
        }
        Skill skill = SkillData.getSkillDeepCopyById(skillId);
        if (skill == null) {
            return;
        }
        skill.setCurrentLevel(1);
        chr.addSkill(skill);
        changed.add(skill);
    }

    private static void removeSkill(Char chr, int skillId, List<Skill> changed) {
        Skill skill = chr.getSkill(skillId);
        if (skill == null) {
            return;
        }
        chr.removeSkill(skillId);
        skill.setCurrentLevel(-1);
        skill.setMasterLevel(-1);
        changed.add(skill);
    }

    public static boolean isChallengerWorld(int worldId) {
        return isChallenger(ServerFeatures.forWorld(worldId));
    }

    /** @return whether a Challenger World leaps its characters to this world (GMS's Quanah World) */
    public static boolean isLeapTarget(int worldId) {
        for (World world : Server.getInstance().getWorlds()) {
            FeatureValues settings = ServerFeatures.forWorld(world.getWorldId().getVal());
            if (isChallenger(settings) && settings.getInt(ServerFeatures.Feature.CHALLENGER_LEAP_WORLD) == worldId) {
                return true;
            }
        }
        return false;
    }

    /** @return whether the client draws and treats this world number as a Challenger World (Etc BurningTypeInfo/100) */
    public static boolean isClientChallengerWorld(int worldId) {
        BurningWindows.Window window = BurningWindows.of(BurningWindows.Kind.HYPER_CHALLENGER);
        return window != null && window.allowWorlds().contains(worldId);
    }

    static WorldType typeOf(int worldId) {
        World world = Server.getInstance().getWorldById(worldId);
        return world == null ? null : world.getWorldType();
    }

    static int lockOf(WorldType type) {
        return type != null && type.isHeroic() ? LOCK_HEROIC : LOCK_INTERACTIVE;
    }

    /** @return why this content is closed to the character, or null when it is open */
    public static String blocked(Char chr, Content content) {
        return isChallenger(chr) ? content.label + " isn't available in a Challenger World." : null;
    }

    public static boolean blocksCashItem(Char chr, int itemId) {
        return CASH_BLOCKS.get().contains(itemId) && isChallenger(chr);
    }

    /** @return why no character can be made, given the type locks of the login's other accounts, or null */
    static String creationBlocker(int characters, int maxChars, int lock, Collection<Integer> otherLocks) {
        if (characters >= maxChars) {
            return String.format("A Challenger World account can have %d characters.", maxChars);
        }
        for (int other : otherLocks) {
            if (other != AccountLedger.NONE && other != lock) {
                return String.format("Your account plays Challenger World %s, so it can't make a character in a "
                        + "Challenger World %s.", other == LOCK_HEROIC ? "Heroic" : "Interactive",
                        lock == LOCK_HEROIC ? "Heroic" : "Interactive");
            }
        }
        return null;
    }

    /** @return the character slots of a Challenger World (the season's maximum; GMS shows 5), or -1 for any other world */
    public static int characterSlots(int worldId) {
        ChallengerSeason season = isChallengerWorld(worldId) ? ChallengerSeason.current() : null;
        return season == null ? -1 : season.maxCharacters();
    }

    /** @return why the account can't make a character in its Challenger World now, or null (also for other worlds) */
    public static String creationBlocker(Account acc) {
        if (acc == null || !isChallengerWorld(acc.getWorldId())) {
            return null;
        }
        ChallengerSeason season = ChallengerSeason.current();
        if (season == null) {
            return "The Challenger World season isn't set up on this server.";
        }
        int lock = lockOf(typeOf(acc.getWorldId()));
        List<Integer> others = new ArrayList<>();
        User user = acc.getUser();
        if (user != null) {
            for (Account other : user.getAccounts()) {
                if (other.getId() != acc.getId()) {
                    others.add(ledger.read(other.getId(), LEDGER_KIND, LOCK_KEY, SwordieCoinRewards.EVER));
                }
            }
        }
        return creationBlocker(acc.getCharacters().size(), season.maxCharacters(), lock, others);
    }

    /** A new character: Equip, Use, Set-up and Etc open to the season's size (before its first save). */
    public static void raiseInventories(Char chr, FeatureValues settings) {
        ChallengerSeason season = isChallenger(settings) ? ChallengerSeason.current() : null;
        if (season == null) {
            return;
        }
        for (Inventory inventory : new Inventory[]{chr.getEquipInventory(), chr.getConsumeInventory(),
                chr.getEtcInventory(), chr.getInstallInventory()}) {
            if (inventory != null && inventory.getSlots() < season.inventorySlots()) {
                inventory.setSlots(Math.min(Inventory.MAX_SLOTS, season.inventorySlots()));
            }
        }
    }

    /** After a character is made: the account is tied to this world's type. */
    public static void onCharacterCreated(Account acc) {
        if (acc == null || !isChallengerWorld(acc.getWorldId())) {
            return;
        }
        int lock = lockOf(typeOf(acc.getWorldId()));
        synchronized (ChallengerWorld.class) {
            if (!ledger.has(acc.getId(), LEDGER_KIND, LOCK_KEY, SwordieCoinRewards.EVER)
                    && !ledger.write(acc.getId(), LEDGER_KIND, LOCK_KEY, SwordieCoinRewards.EVER, lock)) {
                log.error("Challenger World: could not tie account " + acc.getId() + " to its world type");
            }
        }
    }

    /** @return the gifts of this kind (creation, tera) for a world of this type */
    static List<Gift> gifts(String kind, boolean heroic) {
        return GIFTS.get().stream().filter(g -> g.kind().equals(kind) && (!heroic || !g.interactiveOnly())).toList();
    }

    public static boolean isTeraBurning(Char chr) {
        return chr.getAvatarData().getCharacterStat().getBurningType() == BurningModule.TYPE_TERA;
    }

    private static String teraGiftKey(Char chr) {
        return TERA_GIFT_KEY + ":" + chr.getId();
    }

    private static boolean heroic(Char chr) {
        return lockOf(typeOf(chr.getAccount().getWorldId())) == LOCK_HEROIC;
    }

    /** @return the item ids of the Tera Burning gift for the character's world type */
    public static List<Integer> teraGiftItemIds(Char chr) {
        return gifts("tera", heroic(chr)).stream().map(Gift::item).toList();
    }

    /** @return whether quest-ex 102231 says the gift was claimed (the Event List entry's done state) */
    static boolean isTeraGiftDone(Char chr) {
        Quest record = chr.getQuestManager().getQuestById(TERA_GIFT_RECORD);
        return record != null && TERA_GIFT_DONE.equals(record.getProperty(TERA_GIFT_DONE_KEY));
    }

    static void markTeraGiftDone(Char chr) {
        if (isTeraGiftDone(chr)) {
            return;
        }
        Quest record = chr.getQuestManager().putExKeys(TERA_GIFT_RECORD, Map.of(TERA_GIFT_DONE_KEY, TERA_GIFT_DONE));
        chr.write(WvsContext.message(MessagePacket.questRecordExMessage(record)));
    }

    /**
     * The Event List's "Claim Your Tera Burning Gift!" (quest 102231's start script): the gift once per Tera Burning
     * character, all of it into the inventory or nothing.
     */
    public static TeraGiftClaim claimTeraGift(Char chr) {
        if (!isTeraBurning(chr)) {
            return TeraGiftClaim.NOT_TERA;
        }
        List<Item> items = new ArrayList<>();
        for (Gift g : gifts("tera", heroic(chr))) {
            Item item = ItemData.getItemDeepCopy(g.item());
            if (item == null) {
                log.error("Tera Burning gift item {} of character {} is not in the item data", g.item(), chr.getId());
                return TeraGiftClaim.FAILED;
            }
            item.setQuantity(g.count());
            items.add(item);
        }
        return claimTeraGift(chr, items);
    }

    static TeraGiftClaim claimTeraGift(Char chr, List<Item> items) {
        if (!isTeraBurning(chr)) {
            return TeraGiftClaim.NOT_TERA;
        }
        synchronized (ChallengerWorld.class) {
            if (isTeraGiftClaimed(chr)) {
                return TeraGiftClaim.CLAIMED;
            }
            if (!InventoryModule.canHold(chr, items)) {
                return TeraGiftClaim.NO_ROOM;
            }
            if (!ledger.write(chr.getAccount().getId(), LEDGER_KIND, teraGiftKey(chr), SwordieCoinRewards.EVER, 1)) {
                log.error("Tera Burning gift of character {} not given: its claim could not be saved", chr.getId());
                return TeraGiftClaim.FAILED;
            }
        }
        if (!InventoryModule.addItems(chr, items, true)) {
            log.error("Tera Burning gift of character {} did not fit after its claim was saved: sent to the gift box",
                    chr.getId());
            for (Item item : items) {
                EventGifts.give(chr, item.getItemId(), item.getQuantity(), "Tera Burning gift");
            }
        }
        markTeraGiftDone(chr);
        return TeraGiftClaim.GIVEN;
    }

    /**
     * @return whether the character claimed the gift: quest-ex 102231, or the account's record of it (a character that
     * got it on entering the game, before the Event List entry gave it, gets the quest-ex set)
     */
    public static boolean isTeraGiftClaimed(Char chr) {
        if (isTeraGiftDone(chr)) {
            return true;
        }
        int saved = ledger.read(chr.getAccount().getId(), LEDGER_KIND, teraGiftKey(chr), SwordieCoinRewards.EVER);
        if (saved == 1) {
            markTeraGiftDone(chr);
        }
        return saved != AccountLedger.NONE;
    }

    /**
     * On entering the game: the creation gift is not given automatically. GMS shows a "Claim Creation Reward" quest
     * and the player claims it by clicking. Characters that already claimed it (including every character from before
     * this was manual) get the quest completed so the alert goes away.
     */
    public static void onLogin(Char chr) {
        if (!isChallenger(chr)) {
            return;
        }
        try {
            boolean heroic = heroic(chr);
            if (isTeraBurning(chr)) {
                isTeraGiftClaimed(chr);
            }
            if (creationGiftClaimed(chr)) {
                completeCreationGiftQuest(chr);
            } else if (chr.getQuestManager() != null
                    && !chr.getQuestManager().hasQuestCompleted(CREATION_GIFT_QUEST)
                    && !chr.getQuestManager().hasQuestInProgress(CREATION_GIFT_QUEST)) {
                chr.getScriptManager().startQuestNoCheck(CREATION_GIFT_QUEST);
            }
        } catch (Exception e) {
            log.error("Challenger World: creation gift of " + chr.getName(), e);
        }
    }

    /** @return whether this character's account creation gift was already recorded */
    public static boolean creationGiftClaimed(Char chr) {
        return chr != null && chr.getAccount() != null && ledger.has(chr.getAccount().getId(), LEDGER_KIND,
                GIFT_KEY + ":" + chr.getId(), SwordieCoinRewards.EVER);
    }

    /** The reward buttons of each tier: first..last, the slot being the offset unless one is fixed. */
    private enum TierButtons {
        BRONZE("bronze", 3000, 3005),
        SILVER("silver", 3100, 3104),
        GOLD("gold", 3200, 3204),
        PLATINUM("platinum", 3300, 3303),
        EMERALD("emerald", 3400, 3404),
        SAPPHIRE_EXTRA("sapphire", 3504, 3504, 1),
        SAPPHIRE("sapphire", 3500, 3503),
        DIAMOND("diamond", 3600, 3603),
        MASTER_FOURTH("master", 3704, 3704, 4),
        MASTER_FOURTH_ALT("master", 3706, 3706, 4),
        MASTER_FIFTH("master", 3705, 3705, 5),
        MASTER("master", 3700, 3703),
        CHALLENGER("challenger", 9050, 9053);

        static final int FROM_BUTTON = -1;
        final String tier;
        final int first;
        final int last;
        final int fixedSlot;

        TierButtons(String tier, int first, int last) {
            this(tier, first, last, FROM_BUTTON);
        }

        TierButtons(String tier, int first, int last, int fixedSlot) {
            this.tier = tier;
            this.first = first;
            this.last = last;
            this.fixedSlot = fixedSlot;
        }

        static TierButtons of(int button) {
            for (TierButtons buttons : values()) {
                if (button >= buttons.first && button <= buttons.last) {
                    return buttons;
                }
            }
            return null;
        }
    }

    /** UI.wz UIWindowEvent2.img/2606Challengers reward rows: tierBase + slot, with the heroic/interactive variants. */
    private static boolean claimTier(Char chr, int button) {
        TierButtons buttons = TierButtons.of(button);
        if (buttons == null) {
            return false;
        }
        String tier = buttons.tier;
        int slot = buttons.fixedSlot == TierButtons.FROM_BUTTON ? button - buttons.first : buttons.fixedSlot;
        if (!ChallengerMissions.claimTierReward(chr, tier, slot)) {
            chr.chatMessage("This Challenger World reward cannot be claimed now.");
        }
        return true;
    }

    /** Completes the claim quest so the client stops showing "Claim Creation Reward". */
    public static void completeCreationGiftQuest(Char chr) {
        if (chr.getQuestManager() == null) {
            return;
        }
        var qm = chr.getQuestManager();
        var quest = qm.getQuestById(CREATION_GIFT_QUEST);
        if (quest == null) {
            // the quest data may not carry 103061: write the record the helper reads directly
            quest = new Quest(CREATION_GIFT_QUEST, QuestStatus.Started);
            qm.addQuest(quest);
        }
        boolean changed = false;
        if (quest.getStatus() != QuestStatus.Completed) {
            quest.setStatus(QuestStatus.Completed);
            quest.setCompletedTime(FileTime.currentTime());
            changed = true;
        }
        // the window's claim button is enabled while quest-ex 16938 has no reward=1 (ChallengersMain/button:newGift)
        if (!"1".equals(quest.getPropertiesEx().get("reward"))) {
            var ex = new HashMap<>(quest.getPropertiesEx());
            ex.put("reward", "1");
            quest.putPropertiesEx(ex);
            quest.setProperty("reward", "1");
            changed = true;
        }
        if (changed) {
            // write both copies directly: qm.sendRecord is queued while the manager is quiet or held, which left the
            // "Claim Creation Reward" helper on screen for the rest of the session
            chr.write(WvsContext.message(MessagePacket.questRecordMessage(quest)));
            chr.write(WvsContext.message(MessagePacket.questRecordExMessage(quest)));
        }
    }

    /**
     * Gives this character its account's creation gift when it has not had it yet. The Challenger World window's
     * claim button runs this through 2606Challengers_getReward; a login does the same.
     *
     * @return true when the gift was given now, false when it was already claimed or cannot be given
     */
    public static boolean claimCreationGift(Char chr) {
        if (!isChallenger(chr) || chr.getAccount() == null) {
            return false;
        }
        boolean heroic = lockOf(typeOf(chr.getAccount().getWorldId())) == LOCK_HEROIC;
        ChallengerSeason season = ChallengerSeason.current();
        String charKey = GIFT_KEY + ":" + chr.getId();
        int accId = chr.getAccount().getId();
        synchronized (ChallengerWorld.class) {
            if (season == null || !season.isRunning(ChallengerSeason.nowUtc())
                    || ledger.has(accId, LEDGER_KIND, charKey, SwordieCoinRewards.EVER)) {
                return false;
            }
            int given = Math.max(0, ledger.read(accId, LEDGER_KIND, GIFT_KEY, SwordieCoinRewards.EVER));
            if (given == Integer.MAX_VALUE || given >= MAX_CREATION_GIFTS
                    || !ledger.write(accId, LEDGER_KIND, GIFT_KEY, SwordieCoinRewards.EVER, given + 1)) {
                return false;
            }
            if (!ledger.write(accId, LEDGER_KIND, charKey, SwordieCoinRewards.EVER, 1)) {
                // give the counter back: a failed second write must not use up one of the account's characters
                ledger.write(accId, LEDGER_KIND, GIFT_KEY, SwordieCoinRewards.EVER, given);
                return false;
            }
        }
        expandCreationSlots(chr);
        for (Gift g : gifts("creation", heroic)) {
            EventGifts.give(chr, g.item(), g.count(), "Challenger World creation gift: " + g.note());
        }
        completeCreationGiftQuest(chr);
        return true;
    }

    /** The creation perk expands each of the four tabs that is below 64 slots. */
    static void expandCreationSlots(Char chr) {
        for (Inventory inventory : new Inventory[]{chr.getEquipInventory(), chr.getConsumeInventory(),
                chr.getEtcInventory(), chr.getInstallInventory()}) {
            if (inventory != null && inventory.getSlots() < CREATION_SLOTS) {
                inventory.setSlots(Math.min(Inventory.MAX_SLOTS, CREATION_SLOTS));
            }
        }
    }

    /** The Maple Administrator's second page: the current slot counts, as GMS's claim dialog prints them. */
    public static String creationSlotSummary(Char chr) {
        return String.format("The #bEquip,#k #bUse,#k #bEtc,#k #bSet-up tab can be expanded to #b%d slots#k.\r\n"
                        + "(Current Equip tab slots: #r%d#k)\r\n(Current Use slots: #r%d#k)\r\n"
                        + "(Current Etc slots: #r%d#k)\r\n(Current Set-up slots: #r%d#k)\r\n\r\n"
                        + "#r* Only the tabs with fewer than %d slots will be expanded to %d slots#k",
                CREATION_SLOTS, slots(chr.getEquipInventory()), slots(chr.getConsumeInventory()),
                slots(chr.getEtcInventory()), slots(chr.getInstallInventory()), CREATION_SLOTS, CREATION_SLOTS);
    }

    private static int slots(Inventory inventory) {
        return inventory == null ? 0 : inventory.getSlots();
    }

    public static void onButton(Char chr, int ui, int button) {
        if (ui != WINDOW || !isChallenger(chr)) {
            return;
        }
        // the reward page's claim rows are a button range, not a named button (UIWindowEvent2 button:reward:*)
        if (claimTier(chr, button)) {
            return;
        }
        switch (button) {
            case BUTTON_CREATION_GIFT -> chr.getScriptManager().startScript(0, "2606Challengers_getReward", ScriptType.Npc);
            case BUTTON_SHOP -> {
                ChallengerMissions.syncShopPoints(chr);
                chr.getScriptManager().openShop(CHALLENGER_SHOP);
            }
            case BUTTON_WEEKLY_CLAIM -> completeWeekly(chr);
            case BUTTON_WEEKLY_PASS -> {
                if (!ChallengerMissions.weeklyPassAvailable(chr)) {
                    popup(chr, "You already bought this week's Weekly Progression Pass.");
                    return;
                }
                chr.getScriptManager().startScript(0, "challengerWeeklyPass2606_buy", ScriptType.Npc);
            }
            default -> {
            }
        }
    }

    /** The weekly missions reset on the Wednesday reset; called at login and when the window opens. */
    public static void syncWeekly(Char chr) {
        if (!isChallenger(chr)) {
            return;
        }
        resetWeekly(chr);
    }

    /** A near-level kill fills the weekly "Enemies Near Your Level" mission (506011 m0, 5,000). */
    public static void onKill(Char chr) {
        if (!isChallenger(chr)) {
            return;
        }
        resetWeekly(chr);
        int kills = intValue(chr, WEEKLY_HUNT_RECORD, "m0") + 1;
        if (kills >= HUNT_GOAL) {
            setQR(chr, WEEKLY_HUNT_RECORD, "m0", String.valueOf(HUNT_GOAL));
            setQR(chr, WEEKLY_HUNT_RECORD, "state", "1");
        } else {
            setQR(chr, WEEKLY_HUNT_RECORD, "m0", String.valueOf(kills));
        }
    }

    /** A Monster Park clear fills the weekly Monster Park mission (506012 m0 / 6). */
    public static void onMonsterParkClear(Char chr) {
        if (!isChallenger(chr)) {
            return;
        }
        resetWeekly(chr);
        int clears = Math.min(PARK_GOAL, intValue(chr, WEEKLY_PARK_RECORD, "m0") + 1);
        setQR(chr, WEEKLY_PARK_RECORD, "m0", String.valueOf(clears));
        if (clears >= PARK_GOAL) {
            setQR(chr, WEEKLY_PARK_RECORD, "state", "1");
        }
    }

    /** A symbol daily quest fills the weekly Symbol Daily mission (506013 dailyQuest / 12). */
    public static void onSymbolDaily(Char chr) {
        if (!isChallenger(chr)) {
            return;
        }
        resetWeekly(chr);
        int quests = Math.min(DAILY_GOAL, intValue(chr, WEEKLY_DAILY_RECORD, "dailyQuest") + 1);
        setQR(chr, WEEKLY_DAILY_RECORD, "dailyQuest", String.valueOf(quests));
        if (quests >= DAILY_GOAL) {
            setQR(chr, WEEKLY_DAILY_RECORD, "state", "1");
        }
    }

    /** The window's Complete button: 1,500 Challenger Coins once a week when a weekly mission is done. */
    public static void completeWeekly(Char chr) {
        resetWeekly(chr);
        ChallengerSeason season = ChallengerSeason.current();
        if (season == null) {
            popup(chr, "The Challenger World event is not configured.");
            return;
        }
        if (!season.isRunning(ChallengerSeason.nowUtc())) {
            popup(chr, "The Challenger World season has ended.");
            return;
        }
        if ("1".equals(chr.getScriptManager().getQRValue(WORLD_RECORD, "wClear"))) {
            popup(chr, "This week's reward has already been claimed.");
            return;
        }
        boolean done = "1".equals(chr.getScriptManager().getQRValue(WEEKLY_PARK_RECORD, "state"))
                || "1".equals(chr.getScriptManager().getQRValue(WEEKLY_DAILY_RECORD, "state"))
                || intValue(chr, WEEKLY_HUNT_RECORD, "m0") >= HUNT_GOAL;
        if (!done) {
            popup(chr, "Complete one of the three weekly missions first.");
            return;
        }
        // the same account/week key the mission payout uses, so hunting 5,000 and then pressing this cannot pay twice
        if (!ChallengerMissions.claimWeekly(chr, season)) {
            popup(chr, "This week's reward has already been claimed.");
            setQR(chr, WORLD_RECORD, "wClear", "1");
            return;
        }
        if (!ChallengerMissions.grantCoins(chr, WEEKLY_REWARD_COINS)) {
            ChallengerMissions.releaseWeekly(chr, season);
            popup(chr, "The reward could not be given. Please try again.");
            return;
        }
        setQR(chr, WORLD_RECORD, "wClear", "1");
        popup(chr, String.format("You received %,d Challenger Coins.", WEEKLY_REWARD_COINS));
    }

    private static void resetWeekly(Char chr) {
        String week = ResetClock.weekStart(DayOfWeek.WEDNESDAY).format(WEEK);
        if (week.equals(chr.getScriptManager().getQRValue(WORLD_RECORD, "wDate"))) {
            return;
        }
        setQR(chr, WORLD_RECORD, "wDate", week);
        setQR(chr, WORLD_RECORD, "wClear", "0");
        setQR(chr, WEEKLY_HUNT_RECORD, "m0", "0");
        setQR(chr, WEEKLY_HUNT_RECORD, "state", "0");
        setQR(chr, WEEKLY_PARK_RECORD, "m0", "0");
        setQR(chr, WEEKLY_PARK_RECORD, "state", "0");
        setQR(chr, WEEKLY_DAILY_RECORD, "dailyQuest", "0");
        setQR(chr, WEEKLY_DAILY_RECORD, "state", "0");
    }

    private static void setQR(Char chr, int record, String key, String value) {
        QuestManager qm = chr.getQuestManager();
        if (qm == null) {
            return;
        }
        Quest quest = qm.getQuestById(record);
        if (quest == null) {
            quest = qm.newExRecord(record);
        }
        quest.convertQRValueToProperties();
        quest.convertQRExValueToPropertiesEx();
        Map<String, String> all = new LinkedHashMap<>();
        all.putAll(quest.getProperties());
        all.putAll(quest.getPropertiesEx());
        all.put(key, value);
        quest.replaceProperties(all);
        quest.putPropertiesEx(all);
        chr.write(WvsContext.message(
                MessagePacket.questRecordMessage(quest)));
        chr.write(WvsContext.message(
                MessagePacket.questRecordExMessage(quest)));
    }

    private static int intValue(Char chr, int record, String key) {
        try {
            String value = chr.getScriptManager().getQRValue(record, key);
            return value == null || value.isEmpty() ? 0 : Integer.parseInt(value);
        } catch (RuntimeException e) {
            return 0;
        }
    }

    private static void popup(Char chr, String text) {
        chr.write(WvsContext.broadcastMsg(
                BroadcastMsg.popUpMessage(text)));
    }

    /** @return how many of the account's creation gifts are still unclaimed (0 outside a Challenger World) */
    public static int remainingCreationGifts(Char chr) {
        if (!isChallenger(chr) || chr.getAccount() == null) {
            return 0;
        }
        ChallengerSeason season = ChallengerSeason.current();
        if (season == null) {
            return 0;
        }
        int given = Math.max(0, ledger.read(chr.getAccount().getId(), LEDGER_KIND, GIFT_KEY,
                SwordieCoinRewards.EVER));
        // the same cap claimCreationGift enforces, so the count the NPC prints cannot disagree with the gate
        return Math.max(0, MAX_CREATION_GIFTS - given);
    }
}
