package net.swordie.ms.client.character.challenger;

import net.swordie.ms.ServerConstants;
import net.swordie.ms.client.Account;
import net.swordie.ms.client.User;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.constants.FeatureValues;
import net.swordie.ms.constants.ServerFeatures;
import net.swordie.ms.world.WorldType;
import net.swordie.orm.dao.AccountDao;
import net.swordie.orm.dao.CharDao;
import net.swordie.orm.dao.SworDaoFactory;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

/** The season's World Leap to the challenger_leap_world: asked with @worldleap, done at the next world select. */
public final class ChallengerLeap {

    private static final Logger log = LogManager.getLogger(ChallengerLeap.class);
    private static final DateTimeFormatter PERIOD_END = DateTimeFormatter.ofPattern("M/d/yyyy (EEE) h:mm a 'UTC'",
            Locale.US);

    public static final int NO_LEAP = -1;
    /** Server-only record: the world the player asked to leap to. */
    static final int REQUEST_RECORD = 89999928;
    /** GMS v272 opens the first login after the leap in Quanah's Inspector General's Office (Map.wz town, own return map). */
    static final int LEAP_WORLD_START_FIELD = 693100005;
    /** Server-only record: the character came to this world by the World Leap (the world it left). */
    static final int LEAPT_RECORD = 89999929;

    /** What the rules look at, gathered before anything moves. */
    record Facts(boolean challenger, ChallengerSeason season, LocalDateTime now, int target, WorldType from,
                 WorldType to, boolean targetIsChallenger, boolean online, boolean inGuild, boolean married,
                 boolean nameTaken, boolean otherRequested, boolean leaptAlready, boolean targetFull) {
    }

    private ChallengerLeap() {
    }

    static String blocker(Facts f) {
        if (!f.challenger()) {
            return "Only a Challenger World character can World Leap.";
        }
        if (f.season() == null || !f.season().isLeapOpen(f.now())) {
            return "The World Leap isn't open now.";
        }
        if (f.target() == NO_LEAP || f.to() == null || f.targetIsChallenger()) {
            return "This server has no world to leap to.";
        }
        if (f.from() == null || f.from().isHeroic() != f.to().isHeroic()) {
            return "A character can only leap to a world of its own type (Heroic or Interactive).";
        }
        if (f.online()) {
            return "The character has to be logged out to leap.";
        }
        if (f.inGuild()) {
            return "Leave the guild before the World Leap.";
        }
        if (f.married()) {
            return "A married or engaged character can't World Leap.";
        }
        if (f.nameTaken()) {
            return "A character in the new world already has this name.";
        }
        if (f.otherRequested()) {
            return "Another character on your account has already requested a leap.\r\nPlease try again after this "
                    + "character's transfer has been completed.";
        }
        if (f.leaptAlready()) {
            return "Only one character can leap to Quanah.";
        }
        if (f.targetFull()) {
            return "You do not have enough character slots in the world you are trying to transfer to. Please get "
                    + "more character slots first.";
        }
        return null;
    }

    private static Facts facts(Char chr, User user) {
        Account acc = chr.getAccount();
        FeatureValues settings = ServerFeatures.forCharacter(chr);
        int target = settings.getInt(ServerFeatures.Feature.CHALLENGER_LEAP_WORLD);
        CharDao charDao = (CharDao) SworDaoFactory.getByClass(Char.class);
        boolean nameTaken = target != NO_LEAP && charDao.getByNameAndWorld(chr.getName(), target) != null;
        Account to = target == NO_LEAP || user == null ? null : user.getAccountByWorldId(target);
        boolean leaptAlready = to != null && to.getCharacters().stream().anyMatch(ChallengerLeap::hasLeapt);
        boolean targetFull = to != null && to.getCharacters().size() >= ServerConstants.MAX_CHARACTERS;
        return new Facts(ChallengerWorld.isChallenger(settings), ChallengerSeason.current(), ChallengerSeason.nowUtc(),
                target, ChallengerWorld.typeOf(acc.getWorldId()),
                target == NO_LEAP ? null : ChallengerWorld.typeOf(target),
                target != NO_LEAP && ChallengerWorld.isChallengerWorld(target), chr.isOnline(),
                chr.getGuild() != null, chr.isMarried(), nameTaken, otherRequested(chr, user), leaptAlready,
                targetFull);
    }

    private static boolean otherRequested(Char chr, User user) {
        if (user == null) {
            return false;
        }
        for (Account acc : user.getAccounts()) {
            if (ChallengerWorld.isChallengerWorld(acc.getWorldId())) {
                for (Char other : acc.getCharacters()) {
                    if (other.getId() != chr.getId() && isRequested(other)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private static boolean hasLeapt(Char chr) {
        String rec = chr.getQuestManager() == null ? null : chr.getQuestManager().getHiddenRecord(LEAPT_RECORD);
        return rec != null && !rec.isEmpty();
    }

    private static User userOf(Char chr) {
        return chr.getUser() != null ? chr.getUser() : chr.getAccount().getUser();
    }

    /**
     * Moves a character of this login that isn't in the game to the login's account in the leap world; its mesos stay
     * behind (GMS Mover: "You cannot bring Mesos to Quanah World."). Null when it moved.
     */
    public static synchronized String leap(Char chr, User user) {
        if (chr == null || chr.getAccount() == null || user == null) {
            return "Character not found.";
        }
        String blocker = blocker(facts(chr, user));
        if (blocker != null) {
            return blocker;
        }
        Account from = chr.getAccount();
        int target = ServerFeatures.forCharacter(chr).getInt(ServerFeatures.Feature.CHALLENGER_LEAP_WORLD);
        try {
            Account to = user.getAccountByWorldId(target);
            if (to == null) {
                to = new Account(user, target);
                ((AccountDao) SworDaoFactory.getByClass(Account.class)).saveOrUpdate(user, to, null);
                user.addAccount(to);
            }
            if (chr.getQuestManager() != null) {
                chr.getQuestManager().setHiddenRecord(REQUEST_RECORD, "");
                chr.getQuestManager().setHiddenRecord(LEAPT_RECORD, String.valueOf(from.getWorldId()));
            }
            long mesos = chr.getMoney();
            chr.getAvatarData().getCharacterStat().setMoney(0);
            placeAtLeapWorldStart(chr);
            ((CharDao) SworDaoFactory.getByClass(Char.class)).saveOrUpdate(to, chr);
            from.getCharacters().remove(chr);
            to.addCharacter(chr);
            chr.setAccount(to);
            log.info(String.format("Challenger World: %s (%d) leapt from world %d to world %d, leaving %d mesos behind.",
                    chr.getName(), chr.getId(), from.getWorldId(), target, mesos));
            return null;
        } catch (Exception e) {
            log.error("Challenger World: the World Leap of " + chr.getName(), e);
            return "The World Leap failed; the character stays where it was.";
        }
    }

    static void placeAtLeapWorldStart(Char chr) {
        chr.getAvatarData().getCharacterStat().setPosMap(LEAP_WORLD_START_FIELD);
        chr.getAvatarData().getCharacterStat().setPortal(0);
    }

    /**
     * The end of the World Leap period as the Mover shows it ("2/9/2027 (Tue) 11:59 PM UTC": the season's end in the
     * first leap period, then the leap's end), or null when this character has no World Leap now.
     */
    public static String leapPeriodEnd(Char chr) {
        if (openLeapWorld(chr) == NO_LEAP) {
            return null;
        }
        ChallengerSeason season = ChallengerSeason.current();
        LocalDateTime end = ChallengerSeason.nowUtc().isAfter(season.end()) ? season.leapEnd() : season.end();
        return end.format(PERIOD_END);
    }

    /**
     * The worlds the World Transfer window lets this character leap to: the leap world while its World Leap is open,
     * else none (the client then answers the window with "You cannot World Leap from the current world.").
     */
    public static List<Integer> leapWorlds(Char chr) {
        int world = openLeapWorld(chr);
        return world == NO_LEAP ? List.of() : List.of(world);
    }

    private static int openLeapWorld(Char chr) {
        if (chr == null || chr.getAccount() == null) {
            return NO_LEAP;
        }
        FeatureValues settings = ServerFeatures.forCharacter(chr);
        ChallengerSeason season = ChallengerSeason.current();
        if (!ChallengerWorld.isChallenger(settings) || season == null || !season.isLeapOpen(ChallengerSeason.nowUtc())) {
            return NO_LEAP;
        }
        return settings.getInt(ServerFeatures.Feature.CHALLENGER_LEAP_WORLD);
    }

    public static boolean isRequested(Char chr) {
        String rec = chr.getQuestManager() == null ? null : chr.getQuestManager().getHiddenRecord(REQUEST_RECORD);
        return rec != null && !rec.isEmpty();
    }

    /** @return what the player is told: the rules, why not, or that the leap waits for the next world select */
    public static String request(Char chr, boolean confirm) {
        if (chr == null || chr.getAccount() == null) {
            return "Character not found.";
        }
        Facts f = facts(chr, userOf(chr));
        String blocker = blocker(new Facts(f.challenger(), f.season(), f.now(), f.target(), f.from(), f.to(),
                f.targetIsChallenger(), false, f.inGuild(), f.married(), f.nameTaken(), f.otherRequested(),
                f.leaptAlready(), f.targetFull()));
        if (blocker != null) {
            return blocker;
        }
        if (!confirm) {
            return String.format("World Leap: %s moves to world %d for good, with everything it carries. Type "
                    + "@worldleap yes, then log out to the world list and pick this world again.", chr.getName(),
                    f.target());
        }
        chr.getQuestManager().setHiddenRecord(REQUEST_RECORD, String.valueOf(f.target()));
        return chr.getName() + " leaps the next time you pick this world on the world list.";
    }

    /** Before a world's character list: the asked leaps of the login's characters in its Challenger Worlds. */
    public static void onWorldSelect(Account selected) {
        if (selected != null) {
            applyRequested(selected.getUser());
        }
    }

    /**
     * The asked leaps of the login's characters that are out of the game. Run at login too: on GMS the character is in
     * the leap world by the next login's world list.
     */
    public static void applyRequested(User user) {
        if (user == null) {
            return;
        }
        for (Account acc : List.copyOf(user.getAccounts())) {
            if (!ChallengerWorld.isChallengerWorld(acc.getWorldId())) {
                continue;
            }
            for (Char chr : List.copyOf(acc.getCharacters())) {
                if (isRequested(chr)) {
                    String why = leap(chr, user);
                    if (why != null) {
                        log.info(String.format("Challenger World: %s (%d) did not leap: %s", chr.getName(),
                                chr.getId(), why));
                    }
                }
            }
        }
    }

    /**
     * The in-game World Leap button (WORLD_LEAP_REQUEST): the client asks for the leap world and goes back to the
     * title screen; the leap is done when the login picks a world.
     *
     * @return null when the leap is asked for, else why not
     */
    public static String requestFromClient(Char chr, int targetWorld) {
        if (chr == null || chr.getAccount() == null) {
            return "Character not found.";
        }
        Facts f = facts(chr, userOf(chr));
        if (f.target() != targetWorld) {
            return "This world isn't the leap world.";
        }
        String answer = request(chr, true);
        return isRequested(chr) ? null : answer;
    }
}
