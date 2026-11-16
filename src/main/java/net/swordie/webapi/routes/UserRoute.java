package net.swordie.webapi.routes;

import com.sun.net.httpserver.HttpExchange;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import net.swordie.ms.ServerConstants;
import net.swordie.ms.client.User;
import net.swordie.ms.client.character.MaxSlotsModule;
import net.swordie.ms.enums.AccountType;
import net.swordie.orm.dao.SworDaoFactory;
import net.swordie.orm.dao.UserDao;
import net.swordie.ms.connection.db.DatabaseManager;
import net.swordie.webapi.AccountEmail;
import net.swordie.webapi.ApiConstants;
import net.swordie.webapi.Balances;
import net.swordie.webapi.CharacterEdit;
import net.swordie.webapi.CharacterRename;
import net.swordie.webapi.RankingVisibility;
import net.swordie.webapi.Sessions;
import net.swordie.webapi.dto.AccountCharacters;
import net.swordie.webapi.dto.UserDto;
import net.swordie.webapi.protocol.request.ChangePasswordRequest;
import net.swordie.webapi.protocol.request.CreateAccountRequest;
import net.swordie.webapi.protocol.result.GetUserResult;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Path("/users")
public class UserRoute extends BaseResource {

    private static final Logger log = LogManager.getLogger();
    private static final UserDao userDao = (UserDao) SworDaoFactory.getByClass(User.class);

    public static final long RESET_COOLDOWN_MINUTES = 10; // 10 minutes
    public static final long RESET_KEY_VALID_TIME_MINUTES = 24 * 60; // 24 hours

    @POST
    @Path("")
    @Consumes({MediaType.APPLICATION_JSON})
    public void createAccount(@Context HttpExchange exchange, CreateAccountRequest request) {
        if (!ServerConstants.WEB_REGISTRATION_ENABLED) {
            throw new ForbiddenException("Creating accounts is turned off on this server. Ask the server owner.");
        }
        LoginRoute.requireSecure(exchange);
        String address = LoginRoute.clientAddress(exchange);
        if (accountsCreatedRecently(address) >= ServerConstants.WEB_ACCOUNTS_PER_ADDRESS_PER_HOUR
                && ServerConstants.WEB_ACCOUNTS_PER_ADDRESS_PER_HOUR > 0) {
            throw new ForbiddenException("Too many accounts were made from your connection. Try again in an hour.");
        }

        synchronized (ACCOUNT_CREATION_LOCK) {
            request.validate(); // the name and email checks, under the lock so two sign-ups can't take one name
            User user = new User(request.username);
            user.setPasswordAndHash(request.password);
            user.setEmail(request.email);
            user.setCharacterSlots(MaxSlotsModule.START_CHARACTERS);

            user.setRegisterIp(address); // the visitor's address (through a proxy on this PC: the forwarded one)

            userDao.saveOrUpdate(user, null);
        }
        countAccountCreated(address);
    }

    /** Held from the name check to the save by every way of making an account (also the launcher API). */
    public static final Object ACCOUNT_CREATION_LOCK = new Object();

    private static final long ACCOUNT_WINDOW_MS = 60 * 60_000L;
    /** address -> {accounts made, start of its hour}: slows down automated sign-ups */
    private static final Map<String, long[]> accountsByAddress = new ConcurrentHashMap<>();

    /** shared with the launcher API (connection.api) */
    public static long accountsCreatedRecently(String address) {
        long[] v = accountsByAddress.get(address);
        return v == null || System.currentTimeMillis() - v[1] >= ACCOUNT_WINDOW_MS ? 0 : v[0];
    }

    public static void countAccountCreated(String address) {
        long now = System.currentTimeMillis();
        if (accountsByAddress.size() > 10_000) {
            accountsByAddress.values().removeIf(v -> now - v[1] >= ACCOUNT_WINDOW_MS);
        }
        accountsByAddress.compute(address, (k, v) -> v == null || now - v[1] >= ACCOUNT_WINDOW_MS
                ? new long[]{1, now} : new long[]{v[0] + 1, v[1]});
    }

    @GET
    @Path("/{userId}")
    @Produces({MediaType.APPLICATION_JSON})
    public GetUserResult createUserGet(@PathParam("userId") int userId, @HeaderParam(ApiConstants.TOKEN_HEADER) String token) {
        return new GetUserResult(UserDto.fromUser(authorize(token, userId)));
    }

    @GET
    @Path("/{userId}/characters")
    @Produces({MediaType.APPLICATION_JSON})
    public List<Map<String, Object>> getCharacters(@PathParam("userId") int userId,
                                                   @HeaderParam(ApiConstants.TOKEN_HEADER) String token) {
        User user = authorize(token);
        if (user.getId() != userId && user.getAccountType() != AccountType.Admin) {
            throw new ForbiddenException("Those characters aren't on your account.");
        }
        return characters(userId);
    }

    protected List<Map<String, Object>> characters(int userId) {
        return AccountCharacters.of(userId);
    }

    @PUT
    @Path("/{userId}/password")
    @Consumes({MediaType.APPLICATION_JSON})
    public void changePassword(ChangePasswordRequest request, @PathParam("userId") int userId,
                               @HeaderParam(ApiConstants.TOKEN_HEADER) String token, @Context HttpExchange exchange) {
        LoginRoute.requireSecure(exchange);
        request.validate();

        var user = authorize(token, userId);
        var oldPassword = request.currentPassword;
        var newPassword = request.newPassword;

        if (oldPassword == null || !user.isCorrectPassword(oldPassword)) {
            throw new ForbiddenException("Incorrect current password");
        }

        user.setPasswordAndHash(newPassword);
        userDao.saveProperties(user);
    }

    private User requireSelfOrAdmin(String token, int userId) {
        User user = authorize(token);
        if (user.getId() != userId && user.getAccountType() != AccountType.Admin) {
            throw new ForbiddenException("That isn't your account.");
        }
        return user;
    }

    private static String who(User caller) {
        return caller.getAccountType() == AccountType.Admin ? "[Admin] " + caller.getName()
                : "[Web] login " + caller.getId();
    }

    @GET
    @Path("/{userId}/balance")
    @Produces({MediaType.APPLICATION_JSON})
    public Map<String, Object> getBalance(@PathParam("userId") int userId,
                                          @HeaderParam(ApiConstants.TOKEN_HEADER) String token) {
        requireSelfOrAdmin(token, userId);
        return balance(userId);
    }

    protected Map<String, Object> balance(int userId) {
        return Balances.read(userId);
    }

    @PUT
    @Path("/{userId}/email")
    @Consumes({MediaType.APPLICATION_JSON})
    @Produces({MediaType.APPLICATION_JSON})
    public Map<String, Object> changeEmail(Map<String, Object> body, @PathParam("userId") int userId,
                                           @HeaderParam(ApiConstants.TOKEN_HEADER) String token,
                                           @Context HttpExchange exchange) {
        LoginRoute.requireSecure(exchange);
        User user = authorize(token, userId);
        Object password = body == null ? null : body.get("currentPassword");
        if (!(password instanceof String p) || !user.isCorrectPassword(p)) {
            throw new ForbiddenException("Incorrect current password");
        }
        String email;
        synchronized (ACCOUNT_CREATION_LOCK) {
            email = AccountEmail.check(body.get("email"), userId, emailOwners());
            saveEmail(userId, email);
        }
        user.setEmail(email);
        log.info(String.format("[Web] login %d changed its email", userId));
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("message", "Email changed.");
        res.put("email", email);
        return res;
    }

    protected AccountEmail.Owners emailOwners() {
        return AccountEmail.database();
    }

    protected void saveEmail(int userId, String email) {
        storeEmail(userId, email);
    }

    public static void storeEmail(int userId, String email) {
        if (DatabaseManager.executeUpdate("UPDATE users SET email = ? WHERE id = ?", email, userId) != 1) {
            throw new NotFoundException("There's no login with id " + userId + ".");
        }
        User live = Balances.liveUser(userId);
        if (live != null) {
            live.setEmail(email);
        }
    }

    @PUT
    @Path("/{userId}/characters/{charId}/name")
    @Consumes({MediaType.APPLICATION_JSON})
    @Produces({MediaType.APPLICATION_JSON})
    public Map<String, Object> renameCharacter(@PathParam("userId") int userId, @PathParam("charId") int charId,
                                               Map<String, Object> body,
                                               @HeaderParam(ApiConstants.TOKEN_HEADER) String token) {
        User caller = requireSelfOrAdmin(token, userId);
        CharacterRename rename = renamer();
        CharacterRename.Target chr = rename.find(charId);
        if (chr == null || chr.userId() != userId) {
            throw new NotFoundException("That character isn't on this account.");
        }
        CharacterEdit.requireOffline(online(userId));
        Map<String, Object> res = rename.rename(chr, body == null ? null : body.get("name"));
        log.info(String.format("%s renamed character %d from %s to %s (%d Maple Points)", who(caller), charId,
                chr.name(), res.get("name"), (Integer) res.get("maplePointsCharged")));
        return res;
    }

    protected CharacterRename renamer() {
        return CharacterRename.live();
    }

    protected boolean online(int userId) {
        return Sessions.online(userId);
    }

    @PUT
    @Path("/{userId}/characters/{charId}/ranking-hidden")
    @Consumes({MediaType.APPLICATION_JSON})
    @Produces({MediaType.APPLICATION_JSON})
    public Map<String, Object> setRankingHidden(@PathParam("userId") int userId, @PathParam("charId") int charId,
                                                Map<String, Object> body,
                                                @HeaderParam(ApiConstants.TOKEN_HEADER) String token) {
        User caller = requireSelfOrAdmin(token, userId);
        if (!(body != null && body.get("hidden") instanceof Boolean hidden)) {
            throw new BadRequestException("Send {\"hidden\": true} or {\"hidden\": false}.");
        }
        Integer owner = characterOwner(charId);
        if (owner == null || owner != userId) {
            throw new NotFoundException("That character isn't on this account.");
        }
        storeRankingHidden(charId, hidden);
        log.info(String.format("%s %s character %d %s the rankings", who(caller), hidden ? "hid" : "showed", charId,
                hidden ? "from" : "in"));
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("id", charId);
        res.put("rankingHidden", hidden);
        return res;
    }

    protected Integer characterOwner(int charId) {
        return RankingVisibility.owner(charId);
    }

    protected void storeRankingHidden(int charId, boolean hidden) {
        RankingVisibility.set(charId, hidden);
    }

}
