package net.swordie.webapi.routes;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.HeaderParam;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import net.swordie.ms.constants.ItemConstants;
import net.swordie.ms.world.events.BurningEventRefusal.Reason;
import net.swordie.ms.world.events.RunRewards;
import net.swordie.webapi.ApiConstants;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * An item as the launcher's reward editor needs it. Needs the login token of an Admin account.
 * <p>
 * GET /api/admin/items/5  {id, name, kind, maxCount, maxSymbolLevel}: kind is EQUIP, STACK, SYMBOL or SOL_ERDA, maxCount
 *                         the most a reward can give of it and maxSymbolLevel the highest level a symbol is given at
 *                         (0 for any other item); id 0 is Sol Erda; an unknown id answers 404 NOT_FOUND
 */
@Path("/admin/items")
public class ItemLookupRoute extends BaseResource {

    /** the item id the burning rewards use for Sol Erda */
    private static final int SOL_ERDA_ID = 0;
    private static final int NO_SYMBOL_LEVEL = 0;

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
        Kind kind = id == SOL_ERDA_ID ? Kind.SOL_ERDA : ItemConstants.isSymbol(id) ? Kind.SYMBOL
                : ItemConstants.isEquip(id) ? Kind.EQUIP : Kind.STACK;
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("id", id);
        res.put("name", RunRewards.name(id));
        res.put("kind", kind.name());
        res.put("maxCount", RunRewards.maxCount(id));
        res.put("maxSymbolLevel", kind == Kind.SYMBOL ? ItemConstants.getMaxSymbolLevel(id) : NO_SYMBOL_LEVEL);
        return res;
    }
}
