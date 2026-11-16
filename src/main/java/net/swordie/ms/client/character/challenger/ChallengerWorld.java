package net.swordie.ms.client.character.challenger;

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
import net.swordie.ms.constants.FeatureValues;
import net.swordie.ms.constants.ServerFeatures;
import net.swordie.ms.loaders.DataTable;
import net.swordie.ms.world.World;
import net.swordie.ms.world.WorldType;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/** A Challenger World (setting challenger_world): its type's rules plus the season's limits and gifts. */
public final class ChallengerWorld {
    private static final int BEGINNER_CHALLENGER = 80000545;
    private static final int QUANAH_WORLD = 80010573;

    private static final Logger log = LogManager.getLogger(ChallengerWorld.class);

    static final String LEDGER_KIND = "challenger";
    static final String LOCK_KEY = "lock";
    static final String GIFT_KEY = "creation_gift";
    static final String TERA_GIFT_KEY = "tera_gift";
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
        if (chr.getWorld() == null) {
            return;
        }
        boolean quanah = chr.getWorld().getWorldId() == WorldId.Quanah;
        syncWorldPassive(chr, BEGINNER_CHALLENGER, !quanah && isChallenger(chr));
        syncWorldPassive(chr, QUANAH_WORLD, quanah);
    }

    private static void syncWorldPassive(Char chr, int skillId, boolean wanted) {
        boolean hasSkill = chr.hasSkill(skillId);
        if (wanted && !hasSkill) {
            var skill = SkillData.getSkillDeepCopyById(skillId);
            if (skill != null) {
                skill.setCurrentLevel(1);
                chr.addSkill(skill);
            }
        } else if (!wanted && hasSkill) {
            chr.removeSkill(skillId);
        }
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

    /** Tera Burning's gift, on the first entry into the game after the character started it. */
    private static void giveTeraGift(Char chr, boolean heroic) {
        if (chr.getAvatarData().getCharacterStat().getBurningType() != BurningModule.TYPE_TERA) {
            return;
        }
        int accId = chr.getAccount().getId();
        String key = TERA_GIFT_KEY + ":" + chr.getId();
        synchronized (ChallengerWorld.class) {
            if (ledger.has(accId, LEDGER_KIND, key, SwordieCoinRewards.EVER)
                    || !ledger.write(accId, LEDGER_KIND, key, SwordieCoinRewards.EVER, 1)) {
                return;
            }
        }
        for (Gift g : gifts("tera", heroic)) {
            EventGifts.give(chr, g.item(), g.count(), "Tera Burning gift: " + g.note());
        }
    }

    /** On entering the game: the creation gift of a character made here, for the first characters of the account. */
    public static void onLogin(Char chr) {
        if (!isChallenger(chr)) {
            return;
        }
        try {
            boolean heroic = lockOf(typeOf(chr.getAccount().getWorldId())) == LOCK_HEROIC;
            giveTeraGift(chr, heroic);
            ChallengerSeason season = ChallengerSeason.current();
            String charKey = GIFT_KEY + ":" + chr.getId();
            int accId = chr.getAccount().getId();
            synchronized (ChallengerWorld.class) {
                if (season == null || ledger.has(accId, LEDGER_KIND, charKey, SwordieCoinRewards.EVER)) {
                    return;
                }
                int given = Math.max(0, ledger.read(accId, LEDGER_KIND, GIFT_KEY, SwordieCoinRewards.EVER));
                if (given == Integer.MAX_VALUE || given >= season.maxCharacters()
                        || !ledger.write(accId, LEDGER_KIND, GIFT_KEY, SwordieCoinRewards.EVER, given + 1)
                        || !ledger.write(accId, LEDGER_KIND, charKey, SwordieCoinRewards.EVER, 1)) {
                    return;
                }
            }
            for (Gift g : gifts("creation", heroic)) {
                EventGifts.give(chr, g.item(), g.count(), "Challenger World creation gift: " + g.note());
            }
        } catch (Exception e) {
            log.error("Challenger World: creation gift of " + chr.getName(), e);
        }
    }
}
