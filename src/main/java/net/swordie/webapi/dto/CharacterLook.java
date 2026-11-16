package net.swordie.webapi.dto;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.avatar.AvatarLook;
import net.swordie.ms.client.character.items.BodyPart;
import net.swordie.ms.connection.db.DatabaseException;
import net.swordie.ms.connection.db.DatabaseManager;
import net.swordie.ms.constants.ItemConstants;
import net.swordie.ms.constants.JobConstants;
import net.swordie.orm.dao.AvatarLookDao;
import net.swordie.orm.dao.SworDao;
import net.swordie.orm.dao.SworDaoFactory;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

public final class CharacterLook {

    private static final Logger log = LogManager.getLogger();

    private static final AvatarLookDao avatarLookDao = (AvatarLookDao) SworDaoFactory.getByClass(AvatarLook.class);
    private static final String LOOK_ALIAS = "al";
    private static final int IDS_PER_QUERY = 200;

    private static final String LOOK_FROM = "FROM characters c INNER JOIN avatardata ad ON ad.id = c.avatardata "
            + "INNER JOIN avatarlook " + LOOK_ALIAS + " ON " + LOOK_ALIAS + ".id = ad.avatarlook ";

    private record Row(int charId, AvatarLook look) {
    }

    private static final SworDao<Row> LOOK_ROW = (resultSet, alias) -> {
        try {
            return new Row(resultSet.getInt("charid"), avatarLookDao.fromResultSet(resultSet, LOOK_ALIAS));
        } catch (SQLException e) {
            throw new IllegalStateException("Could not read a character look", e);
        }
    };

    private CharacterLook() {
    }

    public static Map<String, Object> of(AvatarLook al) {
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("gender", al.getGender());
        res.put("skin", al.getSkin());
        res.put("face", al.getFace());
        res.put("faceMix", al.isFaceMixed() ? mix(al.getMixedFaceColor(), al.getMixFacePercent()) : null);
        res.put("hair", al.getHair());
        res.put("hairMix", al.isHairMixed() ? mix(al.getMixedHairColor(), al.getMixHairPercent()) : null);
        res.put("job", al.getJob());
        res.put("equips", visibleEquips(al));
        res.put("weapon", al.getWeaponId());
        res.put("cashWeapon", al.getWeaponStickerId());
        res.put("elfEars", al.isDrawElfEar());
        res.put("faceMark", faceMark(al));
        return res;
    }

    private static Map<String, Object> mix(int color, int percent) {
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("color", color);
        res.put("percent", percent);
        return res;
    }

    static Map<Integer, Integer> visibleEquips(AvatarLook al) {
        Map<Integer, Integer> res = new TreeMap<>();
        for (int itemId : new ArrayList<>(al.getHairEquips())) {
            int slot = ItemConstants.isLongOrBigSword(itemId) ? BodyPart.Weapon.getVal()
                    : ItemConstants.getBodyPartFromItem(itemId, al.getGender());
            if (slot != 0) {
                res.put(slot, itemId);
            }
        }
        if (al.getWeaponStickerId() != 0) {
            res.put(BodyPart.Weapon.getVal(), al.getWeaponStickerId());
        } else if (al.getWeaponId() != 0) {
            res.putIfAbsent(BodyPart.Weapon.getVal(), al.getWeaponId());
        }
        return res;
    }

    private static int faceMark(AvatarLook al) {
        if (JobConstants.isDemon(al.getJob())) {
            return al.getDemonSlayerDefFaceAcc();
        }
        if (JobConstants.isXenon(al.getJob())) {
            return al.getXenonDefFaceAcc();
        }
        return 0;
    }

    public static Map<Integer, Map<String, Object>> ofCharacters(Collection<Integer> charIds) {
        Map<Integer, Map<String, Object>> res = new HashMap<>();
        Set<Integer> saved = new LinkedHashSet<>();
        for (int id : charIds) {
            Char chr = AccountCharacters.findOnline(id);
            AvatarLook live = chr == null || chr.getAvatarData() == null ? null : chr.getAvatarData().getAvatarLook();
            if (live != null) {
                res.put(id, of(live));
            } else {
                saved.add(id);
            }
        }
        List<Integer> ids = new ArrayList<>(saved);
        try {
            for (int from = 0; from < ids.size(); from += IDS_PER_QUERY) {
                List<Integer> part = ids.subList(from, Math.min(ids.size(), from + IDS_PER_QUERY));
                String marks = String.join(", ", Collections.nCopies(part.size(), "?"));
                for (Object o : DatabaseManager.executeSelect(LOOK_ROW, "SELECT c.id AS charid, " + LOOK_ALIAS
                        + ".* " + LOOK_FROM + "WHERE c.id IN (" + marks + ")", LOOK_ALIAS, part.toArray())) {
                    if (o instanceof Row row && row.look() != null) {
                        res.put(row.charId(), of(row.look()));
                    }
                }
            }
        } catch (DatabaseException e) {
            log.error("Could not load the looks of characters " + ids, e);
            return res;
        }
        return res;
    }
}
