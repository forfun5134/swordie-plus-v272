package net.swordie.webapi.dto;

import net.swordie.ms.Server;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.JobPathModule;
import net.swordie.ms.connection.db.DatabaseManager;
import net.swordie.ms.world.World;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class AccountCharacters {

    public static final String CHAR_STATS = "FROM characters c INNER JOIN avatardata ad ON ad.id = c.avatardata "
            + "INNER JOIN characterstats cs ON cs.id = ad.characterstat ";

    private AccountCharacters() {
    }

    public static List<Map<String, Object>> of(int userId) {
        var rows = DatabaseManager.queryRows("SELECT c.id AS id, cs.name AS name, cs.level AS level, cs.job AS job, "
                + "cs.subjob AS subjob, cs.pop AS fame, CAST(cs.money AS UNSIGNED) AS mesos, cs.posmap AS map, "
                + "a.worldid AS worldId, COALESCE(c.rankinghidden, 0) AS hidden " + CHAR_STATS
                + "LEFT JOIN accounts a ON a.id = c.accid "
                + "WHERE c.userid = ? ORDER BY cs.level DESC, cs.name", userId);
        List<Integer> ids = new ArrayList<>();
        for (var row : rows) {
            ids.add(num(row.get("id")).intValue());
        }
        var looks = CharacterLook.ofCharacters(ids);
        List<Map<String, Object>> res = new ArrayList<>();
        for (var row : rows) {
            int id = num(row.get("id")).intValue();
            Char online = findOnline(id);
            int level = online != null ? online.getLevel() : num(row.get("level")).intValue();
            int job = online != null ? online.getJob() : num(row.get("job")).intValue();
            int subJob = online != null ? online.getSubJob() : num(row.get("subjob")).intValue();
            int worldId = row.get("worldId") instanceof Number n ? n.intValue() : -1;
            Map<String, Object> c = new LinkedHashMap<>();
            c.put("id", id);
            c.put("name", String.valueOf(row.get("name")));
            c.put("level", level);
            c.put("job", job);
            c.put("className", JobPathModule.getClassName(job, subJob));
            c.put("classGroup", JobPathModule.getClassGroup(job, subJob));
            c.put("worldId", worldId);
            c.put("world", worldName(worldId));
            c.put("fame", online != null ? online.getAvatarData().getCharacterStat().getPop()
                    : num(row.get("fame")).intValue());
            c.put("mesos", online != null ? online.getMoney() : num(row.get("mesos")).longValue());
            c.put("online", online != null);
            c.put("map", online != null ? online.getFieldID() : num(row.get("map")).longValue());
            c.put("look", looks.get(id));
            c.put("rankingHidden", num(row.get("hidden")).intValue() != 0);
            res.add(c);
        }
        return res;
    }

    public static Char findOnline(int charId) {
        for (World world : Server.getInstance().getWorlds()) {
            Char chr = world.getCharByID(charId);
            if (chr != null) {
                return chr;
            }
        }
        return null;
    }

    private static String worldName(int worldId) {
        World world = worldId < 0 ? null : Server.getInstance().getWorldById(worldId);
        return world == null ? null : world.getName();
    }

    private static Number num(Object o) {
        return o instanceof Number n ? n : 0;
    }
}
