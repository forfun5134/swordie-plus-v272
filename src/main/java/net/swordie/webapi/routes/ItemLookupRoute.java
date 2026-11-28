package net.swordie.webapi.routes;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.HeaderParam;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import net.swordie.ms.constants.ItemConstants;
import net.swordie.ms.loaders.ItemSearch;
import net.swordie.ms.loaders.StringData;
import net.swordie.ms.world.events.BurningEventRefusal.Reason;
import net.swordie.ms.world.events.RunRewards;
import net.swordie.ms.world.events.RunRewards.SlotKind;
import net.swordie.webapi.ApiConstants;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * An item as the launcher's reward editor needs it. Needs the login token of an Admin account.
 * <p>
 * GET /api/admin/items/5  {id, name, kind, maxCount, maxSymbolLevel}: kind is EQUIP, STACK, SYMBOL or SOL_ERDA, maxCount
 *                         the most a reward can give of it and maxSymbolLevel the highest level a symbol is given at
 *                         (0 for any other item); id 0 is Sol Erda; an unknown id answers 404 NOT_FOUND
 * <p>
 * GET /api/admin/items?q=elixir&slot=run&limit=50
 *                         {matches: [{id, name, kind, reward, maxCount, maxSymbolLevel, desc}], more}: items whose name
 *                         matches q, best match first (exact name, then names starting with q, then a word starting
 *                         with it, then names containing it); q of digits only also finds that id; fewer than 2
 *                         characters (and not digits) answers no matches. slot is run, beyond or winter and keeps only
 *                         the items that kind of slot gives; without it every named item comes back and reward says
 *                         whether a slot could give it (maxCount only when it does); rewards=true keeps only those a
 *                         slot could give, before the limit is counted. limit is 50 by default, at most
 *                         200; more says the answer stopped at limit with matches left. An unknown slot answers 400
 *                         SLOT_UNKNOWN.
 */
@Path("/admin/items")
public class ItemLookupRoute extends BaseResource {

    /** the item id the burning rewards use for Sol Erda */
    private static final int SOL_ERDA_ID = 0;
    private static final int NO_SYMBOL_LEVEL = 0;
    private static final int DEFAULT_LIMIT = 50;
    private static final int MAX_LIMIT = 200;

    public enum Kind {
        EQUIP, STACK, SYMBOL, SOL_ERDA
    }

    @GET
    @Path("/{id}")
    @Produces({MediaType.APPLICATION_JSON})
    public Map<String, Object> item(@PathParam("id") int id, @HeaderParam(ApiConstants.TOKEN_HEADER) String token) {
        requireAdmin(token);
        if (!RunRewards.isRewardItem(id)) {
            throw EventRunProblems.answer(Response.Status.NOT_FOUND, "No item has the id " + id + ".",
                    Map.of(EventRunProblems.CODE, Reason.NOT_FOUND.name()));
        }
        Kind kind = kindOf(id);
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("id", id);
        res.put("name", RunRewards.name(id));
        res.put("kind", kind.name());
        res.put("maxCount", RunRewards.maxCount(id));
        res.put("maxSymbolLevel", kind == Kind.SYMBOL ? ItemConstants.getMaxSymbolLevel(id) : NO_SYMBOL_LEVEL);
        return res;
    }

    @GET
    @Produces({MediaType.APPLICATION_JSON})
    public Map<String, Object> search(@QueryParam("q") String q, @QueryParam("slot") String slot,
                                      @QueryParam("limit") Integer limit, @QueryParam("rewards") Boolean rewards,
                                      @HeaderParam(ApiConstants.TOKEN_HEADER) String token) {
        requireAdmin(token);
        SlotKind kind = slotKindOf(slot);
        int most = limit == null ? DEFAULT_LIMIT : Math.max(1, Math.min(limit, MAX_LIMIT));
        Map<Integer, String> names = new HashMap<>(StringData.getItemStrings());
        if (kind == null || kind == SlotKind.BEYOND) {
            names.put(SOL_ERDA_ID, RunRewards.name(SOL_ERDA_ID));
        }
        List<Map<String, Object>> matches = new ArrayList<>();
        for (int id : ItemSearch.ranked(names, q)) {
            if (kind != null && RunRewards.itemRefusal(id, kind) != null) {
                continue;
            }
            boolean reward = kind != null || RunRewards.isRewardItem(id);
            if (!reward && Boolean.TRUE.equals(rewards)) {
                continue;
            }
            if (matches.size() == most) {
                return answer(matches, true);
            }
            matches.add(match(id, reward));
        }
        return answer(matches, false);
    }

    private static SlotKind slotKindOf(String slot) {
        if (slot == null) {
            return null;
        }
        try {
            return SlotKind.valueOf(slot.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw EventRunProblems.answer(Response.Status.BAD_REQUEST, "No slot kind is called " + slot + ".",
                    Map.of(EventRunProblems.CODE, RunRewards.Problem.SLOT_UNKNOWN.name()));
        }
    }

    private static Kind kindOf(int id) {
        return id == SOL_ERDA_ID ? Kind.SOL_ERDA : ItemConstants.isSymbol(id) ? Kind.SYMBOL
                : ItemConstants.isEquip(id) ? Kind.EQUIP : Kind.STACK;
    }

    private static Map<String, Object> match(int id, boolean reward) {
        Kind kind = kindOf(id);
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("id", id);
        res.put("name", RunRewards.name(id));
        res.put("kind", kind.name());
        res.put("reward", reward);
        if (reward) {
            res.put("maxCount", RunRewards.maxCount(id));
        }
        res.put("maxSymbolLevel", kind == Kind.SYMBOL ? ItemConstants.getMaxSymbolLevel(id) : NO_SYMBOL_LEVEL);
        res.put("desc", StringData.getItemDesc(id));
        return res;
    }

    private static Map<String, Object> answer(List<Map<String, Object>> matches, boolean more) {
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("matches", matches);
        res.put("more", more);
        return res;
    }
}
