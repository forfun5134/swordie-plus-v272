package net.swordie.webapi.routes;

import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import net.swordie.ms.Server;
import net.swordie.ms.client.Account;
import net.swordie.ms.client.User;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.JobPathModule;
import net.swordie.ms.client.character.avatar.AvatarLook;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.connection.db.DatabaseManager;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.enums.LoginType;
import net.swordie.ms.ext.ServerHooks;
import net.swordie.ms.handlers.LoginHandler;
import net.swordie.ms.world.World;
import net.swordie.orm.dao.AvatarLookDao;
import net.swordie.orm.dao.CharDao;
import net.swordie.orm.dao.CharacterStatDao;
import net.swordie.orm.dao.SworDaoFactory;
import net.swordie.orm.dao.UserDao;
import net.swordie.webapi.ApiConstants;
import net.swordie.webapi.CharacterEdit;
import net.swordie.webapi.CharacterInventory;
import net.swordie.webapi.CharacterRename;
import net.swordie.webapi.Sessions;
import net.swordie.webapi.dto.AccountCharacters;
import net.swordie.webapi.dto.CharacterLook;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Path("/admin/characters")
public class AdminCharacterRoute extends BaseResource {

    public static final int MAX_PAGE_SIZE = 100;
    private static final Logger log = LogManager.getLogger();
    private static final CharDao charDao = (CharDao) SworDaoFactory.getByClass(Char.class);
    private static final CharacterStatDao statDao = (CharacterStatDao) SworDaoFactory.getByClass(CharacterStat.class);
    private static final AvatarLookDao lookDao = (AvatarLookDao) SworDaoFactory.getByClass(AvatarLook.class);
    private static final UserDao userDao = (UserDao) SworDaoFactory.getByClass(User.class);

    @GET
    @Path("")
    @Produces({MediaType.APPLICATION_JSON})
    public Map<String, Object> search(@QueryParam("q") String q, @QueryParam("page") @DefaultValue("1") int page,
                                      @QueryParam("size") @DefaultValue("50") int size,
                                      @HeaderParam(ApiConstants.TOKEN_HEADER) String token) {
        requireAdmin(token);
        int pageSize = pageSize(size);
        int pageNo = Math.max(1, page);
        String search = q == null ? "" : q.trim();
        String like = "%" + search.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
        int id = -1;
        try {
            id = Integer.parseInt(search);
        } catch (NumberFormatException ignored) {
        }
        String from = AccountCharacters.CHAR_STATS + "LEFT JOIN accounts a ON a.id = c.accid "
                + "LEFT JOIN users u ON u.id = c.userid WHERE (? = '' OR c.id = ? OR cs.name LIKE ?) "
                + ServerHooks.sqlExcludeAutomated("u");
        int total = DatabaseManager.count("SELECT COUNT(*) " + from, search, id, like);
        List<Map<String, Object>> list = new ArrayList<>();
        for (var row : DatabaseManager.queryRows("SELECT c.id AS id, cs.name AS name, cs.level AS level, "
                + "cs.job AS job, cs.subjob AS subjob, c.userid AS userId, u.name AS login, a.worldid AS worldId "
                + from + "ORDER BY cs.level DESC, c.id LIMIT ? OFFSET ?", search, id, like, pageSize,
                offset(pageNo, pageSize))) {
            int charId = number(row.get("id"));
            int job = number(row.get("job"));
            Map<String, Object> c = new LinkedHashMap<>();
            c.put("id", charId);
            c.put("name", String.valueOf(row.get("name")));
            c.put("level", number(row.get("level")));
            c.put("job", job);
            c.put("className", JobPathModule.getClassName(job, number(row.get("subjob"))));
            c.put("userId", number(row.get("userId")));
            c.put("login", row.get("login") == null ? null : String.valueOf(row.get("login")));
            c.put("worldId", row.get("worldId") instanceof Number n ? n.intValue() : -1);
            c.put("online", findOnline(charId) != null);
            list.add(c);
        }
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("total", total);
        res.put("page", pageNo);
        res.put("size", pageSize);
        res.put("characters", list);
        return res;
    }

    @GET
    @Path("/{id}")
    @Produces({MediaType.APPLICATION_JSON})
    public Map<String, Object> get(@PathParam("id") int id, @HeaderParam(ApiConstants.TOKEN_HEADER) String token) {
        requireAdmin(token);
        Char online = findOnline(id);
        Char chr = online != null ? online : load(id);
        CharacterStat stat = chr.getAvatarData().getCharacterStat();
        var extra = DatabaseManager.queryRows("SELECT c.userid AS userId, a.worldid AS worldId, "
                + "COALESCE(c.rankinghidden, 0) AS hidden, c.lastrename AS lastRename FROM characters c "
                + "LEFT JOIN accounts a ON a.id = c.accid WHERE c.id = ?", id);
        var row = extra.isEmpty() ? Map.<String, Object>of() : extra.get(0);
        int worldId = row.get("worldId") instanceof Number n ? n.intValue() : -1;
        World world = worldId < 0 ? null : Server.getInstance().getWorldById(worldId);
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("id", id);
        res.put("name", stat.getName());
        res.put("userId", row.get("userId") instanceof Number n ? n.intValue() : chr.getUserId());
        res.put("worldId", worldId);
        res.put("world", world == null ? null : world.getName());
        res.put("online", online != null);
        res.put("level", stat.getLevel());
        res.put("job", stat.getJob());
        res.put("className", JobPathModule.getClassName(stat.getJob(), stat.getSubJob()));
        res.put("exp", stat.getExp());
        res.put("str", stat.getStr());
        res.put("dex", stat.getDex());
        res.put("int", stat.getInt());
        res.put("luk", stat.getLuk());
        res.put("hp", stat.getHp());
        res.put("maxHp", stat.getMaxHp());
        res.put("mp", stat.getMp());
        res.put("maxMp", stat.getMaxMp());
        res.put("ap", stat.getAp());
        res.put("sp", stat.getSp());
        res.put("extendSp", stat.getExtendSP() == null ? 0 : stat.getExtendSP().getTotalSp());
        res.put("fame", stat.getPop());
        res.put("meso", stat.getMoney());
        res.put("map", online != null ? online.getFieldID() : stat.getPosMap());
        res.put("gender", stat.getGender());
        res.put("skin", stat.getSkin());
        res.put("hair", stat.getHair());
        res.put("face", stat.getFace());
        res.put("rankingHidden", number(row.get("hidden")) != 0);
        res.put("lastRename", row.get("lastRename") instanceof Number n ? Instant.ofEpochMilli(n.longValue()).toString()
                : null);
        res.put("look", online != null ? CharacterLook.of(online.getAvatarData().getAvatarLook())
                : CharacterLook.ofCharacters(List.of(id)).get(id));
        return res;
    }

    @PUT
    @Path("/{id}")
    @Consumes({MediaType.APPLICATION_JSON})
    @Produces({MediaType.APPLICATION_JSON})
    public Map<String, Object> edit(@PathParam("id") int id, Map<String, Object> body,
                                    @HeaderParam(ApiConstants.TOKEN_HEADER) String token) {
        User admin = requireAdmin(token);
        Char chr = load(id);
        CharacterEdit.requireOffline(isOnline(chr));
        CharacterStat stat = chr.getAvatarData().getCharacterStat();
        AvatarLook look = chr.getAvatarData().getAvatarLook();
        String oldName = stat.getName();
        List<String> changed;
        synchronized (CharacterRename.NAME_LOCK) {
            changed = CharacterEdit.apply(stat, look, body,
                    CharacterEdit.Rules.ofGame(name -> charDao.getByName(name) != null));
            if (!changed.isEmpty()) {
                statDao.saveOrUpdate(stat);
            }
            if (look != null && (changed.contains("skin") || changed.contains("hair") || changed.contains("face"))) {
                lookDao.saveOrUpdate(look);
            }
        }
        log.info(String.format("[Admin] %s edited character %s (id %d): %s", admin.getName(), oldName, id,
                String.join(", ", changed)));
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("message", changed.isEmpty() ? "Nothing to change." : stat.getName() + " updated.");
        res.put("changed", changed);
        return res;
    }

    @DELETE
    @Path("/{id}")
    @Produces({MediaType.APPLICATION_JSON})
    public Map<String, Object> delete(@PathParam("id") int id, @HeaderParam(ApiConstants.TOKEN_HEADER) String token) {
        User admin = requireAdmin(token);
        Char loaded = load(id);
        CharacterEdit.requireOffline(isOnline(loaded));
        User user = userDao.getById(loaded.getUserId());
        Account account = user == null ? null : user.getAccounts().stream()
                .filter(a -> a.hasCharacter(id)).findFirst().orElse(null);
        Char chr = account == null ? null : account.getCharById(id);
        if (chr == null) {
            throw new NotFoundException("Character " + id + " isn't on a world account.");
        }
        account.setUser(user);
        String name = chr.getName();
        World world = Server.getInstance().getWorldById(account.getWorldId());
        LoginType result = LoginHandler.deleteCharacter(account, chr, world);
        if (result == LoginType.DeleteCharacterFailedOnGuildMaster) {
            throw new ClientErrorException("This character leads a guild with other members: hand the guild over or "
                    + "disband it first.", Response.Status.CONFLICT);
        }
        if (result != LoginType.Success) {
            throw new ClientErrorException("The game refused to delete this character (" + result + ").",
                    Response.Status.CONFLICT);
        }
        log.info(String.format("[Admin] %s deleted character %s (id %d) of login %d", admin.getName(), name, id,
                user.getId()));
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("message", name + " deleted.");
        res.put("id", id);
        return res;
    }

    @GET
    @Path("/{id}/inventory")
    @Produces({MediaType.APPLICATION_JSON})
    public Map<String, Object> inventory(@PathParam("id") int id,
                                         @HeaderParam(ApiConstants.TOKEN_HEADER) String token) {
        requireAdmin(token);
        Char online = findOnline(id);
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("id", id);
        res.put("online", online != null);
        res.put("inventories", CharacterInventory.read(online != null ? online : load(id)));
        return res;
    }

    @POST
    @Path("/{id}/inventory")
    @Consumes({MediaType.APPLICATION_JSON})
    @Produces({MediaType.APPLICATION_JSON})
    public Map<String, Object> give(@PathParam("id") int id, Map<String, Object> body,
                                    @HeaderParam(ApiConstants.TOKEN_HEADER) String token) {
        User admin = requireAdmin(token);
        CharacterInventory.Give give = CharacterInventory.parseGive(body);
        Char online = findOnline(id);
        Map<String, Object> res;
        String name;
        if (online != null) {
            name = online.getName();
            res = CharacterInventory.giveOnline(online, give);
        } else {
            Char chr = load(id);
            CharacterEdit.requireOffline(isOnline(chr));
            name = chr.getName();
            res = CharacterInventory.giveOffline(chr, give);
        }
        res.put("online", online != null);
        log.info(String.format("[Admin] %s gave %,d of item %d to character %s (id %d)%s%s", admin.getName(),
                give.quantity(), give.itemId(), name, id, give.expireDays() == null ? ""
                        : ", expiring in " + give.expireDays() + " days", online != null ? ", online" : ""));
        return res;
    }

    @DELETE
    @Path("/{id}/inventory/{type}/{slot}")
    @Produces({MediaType.APPLICATION_JSON})
    public Map<String, Object> removeBySlot(@PathParam("id") int id, @PathParam("type") String type,
                                            @PathParam("slot") int slot, @QueryParam("quantity") Integer quantity,
                                            @HeaderParam(ApiConstants.TOKEN_HEADER) String token) {
        User admin = requireAdmin(token);
        InvType invType = CharacterInventory.type(type);
        return remove(admin, id, quantity, chr -> CharacterInventory.find(chr, invType, slot));
    }

    @DELETE
    @Path("/{id}/inventory")
    @Produces({MediaType.APPLICATION_JSON})
    public Map<String, Object> removeByItem(@PathParam("id") int id, @QueryParam("itemId") Integer itemId,
                                            @QueryParam("quantity") Integer quantity,
                                            @HeaderParam(ApiConstants.TOKEN_HEADER) String token) {
        User admin = requireAdmin(token);
        if (itemId == null) {
            throw new BadRequestException("Send ?itemId=, or use /inventory/{type}/{slot}.");
        }
        return remove(admin, id, quantity, chr -> CharacterInventory.findById(chr, itemId));
    }

    private interface ItemPick {
        Item pick(Char chr);
    }

    private Map<String, Object> remove(User admin, int id, Integer quantity, ItemPick pick) {
        if (quantity != null && quantity < 1) {
            throw new BadRequestException("quantity must be 1 or more (leave it out to remove the whole stack).");
        }
        Char online = findOnline(id);
        Map<String, Object> res;
        String name;
        if (online != null) {
            name = online.getName();
            Item item = pick.pick(online);
            res = CharacterInventory.removeOnline(online, item, quantity == null ? item.getQuantity() : quantity);
        } else {
            Char chr = load(id);
            CharacterEdit.requireOffline(isOnline(chr));
            name = chr.getName();
            Item item = pick.pick(chr);
            res = CharacterInventory.removeOffline(item, quantity == null ? item.getQuantity() : quantity);
        }
        res.put("online", online != null);
        log.info(String.format("[Admin] %s removed %,d of item %s from %s slot %s of character %s (id %d)%s",
                admin.getName(), (Integer) res.get("removed"), res.get("itemId"), res.get("inventory"), res.get("slot"),
                name, id, online != null ? ", online" : ""));
        return res;
    }

    static int pageSize(int size) {
        return Math.max(1, Math.min(MAX_PAGE_SIZE, size));
    }

    static long offset(int page, int size) {
        return (Math.max(1L, page) - 1) * pageSize(size);
    }

    protected Char load(int id) {
        Char chr = charDao.getById(id);
        if (chr == null) {
            throw new NotFoundException("There's no character with id " + id + ".");
        }
        return chr;
    }

    protected Char findOnline(int id) {
        return AccountCharacters.findOnline(id);
    }

    protected boolean isOnline(Char chr) {
        return Sessions.online(chr.getUserId());
    }

    private static int number(Object o) {
        return o instanceof Number n ? n.intValue() : 0;
    }
}
