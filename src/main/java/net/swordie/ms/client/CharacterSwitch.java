package net.swordie.ms.client;

import net.swordie.ms.Server;
import net.swordie.ms.ServerSettings;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.netty.SwitchCharWatch;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.handlers.header.OutHeader;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import net.swordie.ms.handlers.executors.EventManager;

import java.security.SecureRandom;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Switch Characters. The client sends USER_SWITCH_CHARACTER_REQUEST (int target id, str ".", byte), gets
 * USER_SWITCH_CHARACTER_RESULT 0 and asks for a relogin cookie (REQUEST_RELOGIN_COOKIE: target id, "."). With the
 * cookie (ISSUE_RELOGIN_COOKIE) it leaves the field under the loading screen, logs in again with the cookie and picks
 * the world and the target character by itself. A login with the ticket (same login id and address, within a
 * minute, once) is let through to that character.
 */
public final class CharacterSwitch {
    private static final Logger log = LogManager.getRootLogger();

    /** false: everyone but switch.testUsers gets the title screen and picks the character by hand. */
    public static final boolean ENABLED = true;

    /** Login names that get the full flow while ENABLED is false (server.properties switch.testUsers). */
    private static final Set<String> TEST_USERS = parseNames(ServerSettings.getString("switch.testUsers", ""));

    private static final long TTL_MS = 60_000;
    private static final long COOKIE_WAIT_MS = 2_000;
    private static final byte RESULT_OK = 0;
    private static final byte RESULT_REFUSED = 2;
    private static final String TARGET_TAG = ".";
    private static final int COOKIE_LENGTH = 206;
    private static final String COOKIE_CHARS =
            "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789_~";
    private static final SecureRandom random = new SecureRandom();

    public record Ticket(int targetId, int worldId, int channelId, String ip, byte[] machineId, long expires,
                         String cookie) {
        boolean isExpired(long now) {
            return now > expires;
        }

        /** The client got the cookie: it logs in again and picks the world and the character by itself. */
        public boolean cookieIssued() {
            return cookie != null;
        }

        Ticket withCookie(String cookie) {
            return new Ticket(targetId, worldId, channelId, ip, machineId, expires, cookie);
        }
    }

    /** By login (user) id. */
    private static final Map<Integer, Ticket> tickets = new ConcurrentHashMap<>();

    private CharacterSwitch() {
    }

    private static Set<String> parseNames(String list) {
        Set<String> names = new java.util.HashSet<>();
        for (String s : list.split(",")) {
            if (!s.isBlank()) {
                names.add(s.trim().toLowerCase(Locale.ROOT));
            }
        }
        return names;
    }

    private static boolean enabledFor(Client c) {
        if (ENABLED) {
            return true;
        }
        User user = c.getUser();
        return user != null && user.getName() != null && TEST_USERS.contains(user.getName().toLowerCase(Locale.ROOT));
    }

    public static void handleRequest(Client c, InPacket inPacket) {
        Char chr = c.getChr();
        if (chr == null) {
            return;
        }
        if (!enabledFor(c)) {
            c.write(WvsContext.returnToTitle());
            return;
        }
        try {
            int targetId = inPacket.decodeInt();
            String refusal = refusal(chr, targetId);
            if (refusal != null) {
                chr.chatMessage(refusal);
                c.write(refused());
                return;
            }
            User user = c.getUser();
            byte[] machineId = c.getMachineID();
            if (machineId == null) {
                // the move into the game checks the machine id against the login's; without one, pick by hand
                log.info(String.format("[Switch] %s: no machine id on this connection, title screen only", c.getIP()));
            } else {
                long now = System.currentTimeMillis();
                purgeExpired(now);
                Ticket ticket = new Ticket(targetId, chr.getAccount().getWorldId(), c.getChannel(), c.getIP(),
                        machineId.clone(), now + TTL_MS, null);
                tickets.put(user.getId(), ticket);
                log.info(String.format("[Switch] %s: login id %d, character %d -> %d, waiting for the cookie request",
                        c.getIP(), user.getId(), chr.getId(), targetId));
                c.write(accepted(targetId));
                EventManager.addEvent(() -> titleIfNoCookieRequest(c, user.getId(), ticket), COOKIE_WAIT_MS);
                return;
            }
            c.write(WvsContext.returnToTitle());
            SwitchCharWatch.INSTANCE.onTitleSent(c);
        } catch (Exception e) {
            log.error("[Switch] request failed, back to the title screen", e);
            c.write(WvsContext.returnToTitle());
        }
    }

    /**
     * REQUEST_RELOGIN_COOKIE: the switch's cookie when it names the ticket's target; target 0 (the menu's exit) gets a
     * cookie for the character list; anything else the title screen.
     */
    public static void handleCookieRequest(Client c, int targetId) {
        User user = c.getUser();
        if (targetId == 0) {
            // the menu's exit: GMS issues the cookie and the client logs in again to its character list
            log.info(String.format("[Switch] %s: login id %d, cookie for the character list", c.getIP(),
                    user == null ? 0 : user.getId()));
            c.write(reloginCookie(newCookie(), 0));
            SwitchCharWatch.INSTANCE.onTitleSent(c);
            return;
        }
        Ticket ticket = user == null ? null : tickets.get(user.getId());
        if (ticket == null || ticket.targetId() != targetId || ticket.cookieIssued()
                || ticket.isExpired(System.currentTimeMillis())) {
            c.write(WvsContext.returnToTitle());
            return;
        }
        String cookie = newCookie();
        if (!tickets.replace(user.getId(), ticket, ticket.withCookie(cookie))) {
            c.write(WvsContext.returnToTitle());
            return;
        }
        log.info(String.format("[Switch] %s: login id %d, cookie for character %d", c.getIP(), user.getId(),
                targetId));
        c.write(reloginCookie(cookie, targetId));
        SwitchCharWatch.INSTANCE.onTitleSent(c);
    }

    private static void titleIfNoCookieRequest(Client c, int userId, Ticket ticket) {
        if (tickets.get(userId) != ticket) {
            return;
        }
        log.info(String.format("[Switch] %s: login id %d sent no cookie request, back to the title", c.getIP(),
                userId));
        c.write(WvsContext.returnToTitle());
        SwitchCharWatch.INSTANCE.onTitleSent(c);
    }

    /** GMS's cookie: 206 characters of A-Z a-z 0-9 _ ~ (v272 ISSUE_RELOGIN_COOKIE, 212 bytes with the target id). */
    private static String newCookie() {
        StringBuilder cookie = new StringBuilder(COOKIE_LENGTH);
        for (int i = 0; i < COOKIE_LENGTH; i++) {
            cookie.append(COOKIE_CHARS.charAt(random.nextInt(COOKIE_CHARS.length())));
        }
        return cookie.toString();
    }

    private static String refusal(Char chr, int targetId) {
        Account account = chr.getAccount();
        if (targetId == chr.getId()) {
            return "You are already playing that character.";
        }
        if (account == null || !account.hasCharacter(targetId)) {
            return "That character is not on this account in this world.";
        }
        if (chr.isInCashShop() || chr.isInAuctionHouse()) {
            return "You cannot switch characters here.";
        }
        if (Server.getInstance().isInShutdown()) {
            return "The server is restarting.";
        }
        return null;
    }

    /**
     * The ticket of a login that just authenticated with its launch token, if it was issued to this login id from
     * this address less than a minute ago. Used up when returned; another address leaves it to expire.
     */
    public static Ticket takeTicket(int userId, String ip) {
        long now = System.currentTimeMillis();
        purgeExpired(now);
        Ticket ticket = tickets.get(userId);
        if (ticket == null || ticket.isExpired(now) || !ticket.ip().equals(ip)) {
            return null;
        }
        return tickets.remove(userId, ticket) ? ticket : null;
    }

    private static void purgeExpired(long now) {
        tickets.values().removeIf(t -> t.isExpired(now));
    }

    static OutPacket accepted(int targetId) {
        OutPacket outPacket = new OutPacket(OutHeader.USER_SWITCH_CHARACTER_RESULT);
        outPacket.encodeByte(RESULT_OK);
        outPacket.encodeInt(targetId);
        outPacket.encodeByte(1);
        outPacket.encodeString(TARGET_TAG);
        return outPacket;
    }

    public static OutPacket reloginCookie(String cookie, int targetId) {
        OutPacket outPacket = new OutPacket(OutHeader.ISSUE_RELOGIN_COOKIE);
        outPacket.encodeString(cookie);
        outPacket.encodeInt(targetId);
        if (targetId != 0) {
            outPacket.encodeString(TARGET_TAG);
        }
        return outPacket;
    }

    /** USER_SWITCH_CHARACTER_RESULT 2: "You cannot do that at the moment." */
    private static OutPacket refused() {
        OutPacket outPacket = new OutPacket(OutHeader.USER_SWITCH_CHARACTER_RESULT);
        outPacket.encodeByte(RESULT_REFUSED);
        return outPacket;
    }
}
