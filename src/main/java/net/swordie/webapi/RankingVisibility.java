package net.swordie.webapi;

import net.swordie.ms.connection.db.DatabaseManager;
import net.swordie.webapi.site.SiteData;

public final class RankingVisibility {

    public static final String VISIBLE_SQL = "AND " + shown("c") + " ";

    private RankingVisibility() {
    }

    public static String shown(String characterAlias) {
        return "COALESCE(" + characterAlias + ".rankinghidden, 0) = 0";
    }

    public static Integer owner(int charId) {
        var rows = DatabaseManager.queryRows("SELECT userid AS userId FROM characters WHERE id = ?", charId);
        return rows.isEmpty() || !(rows.get(0).get("userId") instanceof Number n) ? null : n.intValue();
    }

    public static void set(int charId, boolean hidden) {
        DatabaseManager.executeUpdate("UPDATE characters SET rankinghidden = ? WHERE id = ?", hidden ? 1 : 0, charId);
        SiteData.clearCache();
    }
}
