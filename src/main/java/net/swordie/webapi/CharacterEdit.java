package net.swordie.webapi;

import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.ClientErrorException;
import jakarta.ws.rs.core.Response;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.avatar.AvatarLook;
import net.swordie.ms.constants.GameConstants;
import net.swordie.ms.constants.ItemConstants;
import net.swordie.ms.constants.JobConstants;
import net.swordie.ms.loaders.FieldData;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.ForbiddenWordsData;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.IntPredicate;
import java.util.function.Predicate;

/** What the admin API may change on a character that isn't playing, checked against the game's own limits. */
public final class CharacterEdit {

    public static final int MAX_STAT = Short.MAX_VALUE;
    public static final int MAX_HP_MP = 500_000;
    private static final List<String> FIELDS = List.of("level", "job", "map", "str", "dex", "int", "luk", "hp", "mp",
            "ap", "sp", "meso", "name", "fame", "skin", "hair", "face");

    /** The data the values are checked against. */
    public record Rules(IntPredicate jobExists, IntPredicate mapExists, Predicate<String> nameTaken,
                        IntPredicate lookExists) {
        public Rules(IntPredicate jobExists, IntPredicate mapExists, Predicate<String> nameTaken) {
            this(jobExists, mapExists, nameTaken, id -> true);
        }

        public static Rules ofGame(Predicate<String> nameTaken) {
            return new Rules(job -> JobConstants.JobEnum.getJobById(job) != null,
                    map -> FieldData.getFieldInfoById(map) != null, nameTaken,
                    id -> ItemData.getEquipInfoById(id) != null);
        }
    }

    private CharacterEdit() {
    }

    public static void requireOffline(boolean online) {
        if (online) {
            throw new ClientErrorException("This character's account is online. Changes are only made while they "
                    + "are logged out, or the server would save over them.", Response.Status.CONFLICT);
        }
    }

    /** Checks every value in the body and, only when all are fine, writes them to the stats. @return the changed fields */
    public static List<String> apply(CharacterStat stat, Map<String, Object> body, Rules rules) {
        return apply(stat, null, body, rules);
    }

    public static List<String> apply(CharacterStat stat, AvatarLook look, Map<String, Object> body, Rules rules) {
        if (body == null) {
            throw new BadRequestException("Send the values to change as JSON.");
        }
        for (String key : body.keySet()) {
            if (!FIELDS.contains(key)) {
                throw new BadRequestException("Unknown field '" + key + "'. You can change: " + String.join(", ", FIELDS));
            }
        }
        List<Runnable> writes = new ArrayList<>();
        List<String> changed = new ArrayList<>();
        for (String key : FIELDS) {
            if (!body.containsKey(key)) {
                continue;
            }
            Object value = body.get(key);
            changed.add(key);
            switch (key) {
                case "level" -> {
                    int level = number(key, value, 1, GameConstants.MAX_CHAR_LEVEL);
                    writes.add(() -> stat.setLevel(level));
                }
                case "job" -> {
                    int job = number(key, value, 0, Short.MAX_VALUE);
                    if (!rules.jobExists().test(job)) {
                        throw new BadRequestException(job + " isn't a job id.");
                    }
                    writes.add(() -> stat.setJob(job));
                }
                case "map" -> {
                    int map = number(key, value, 0, Integer.MAX_VALUE);
                    if (!rules.mapExists().test(map)) {
                        throw new BadRequestException("There's no map " + map + ".");
                    }
                    writes.add(() -> {
                        stat.setPosMap(map);
                        stat.setPortal(0);
                    });
                }
                case "str" -> {
                    int v = number(key, value, 0, MAX_STAT);
                    writes.add(() -> stat.setStr(v));
                }
                case "dex" -> {
                    int v = number(key, value, 0, MAX_STAT);
                    writes.add(() -> stat.setDex(v));
                }
                case "int" -> {
                    int v = number(key, value, 0, MAX_STAT);
                    writes.add(() -> stat.setInt(v));
                }
                case "luk" -> {
                    int v = number(key, value, 0, MAX_STAT);
                    writes.add(() -> stat.setLuk(v));
                }
                case "ap" -> {
                    int v = number(key, value, 0, MAX_STAT);
                    writes.add(() -> stat.setAp(v));
                }
                case "sp" -> {
                    int v = number(key, value, 0, MAX_STAT);
                    writes.add(() -> stat.setSp(v));
                }
                case "hp" -> {
                    int v = number(key, value, 1, MAX_HP_MP);
                    writes.add(() -> {
                        stat.setHp(v);
                        stat.setMaxHp(Math.max(stat.getMaxHp(), v));
                    });
                }
                case "mp" -> {
                    int v = number(key, value, 0, MAX_HP_MP);
                    writes.add(() -> {
                        stat.setMp(v);
                        stat.setMaxMp(Math.max(stat.getMaxMp(), v));
                    });
                }
                case "meso" -> {
                    long v = number(key, value, 0, GameConstants.MAX_MONEY);
                    writes.add(() -> stat.setMoney(v));
                }
                case "name" -> {
                    String name = value == null ? "" : String.valueOf(value).trim();
                    if (!GameConstants.isValidName(name) || ForbiddenWordsData.isForbiddenIGN(name)) {
                        throw new BadRequestException("Names are 4-13 letters or numbers and can't use blocked words.");
                    }
                    if (!name.equals(stat.getName()) && rules.nameTaken().test(name)) {
                        throw new ClientErrorException("That name is taken.", Response.Status.CONFLICT);
                    }
                    writes.add(() -> stat.setName(name));
                }
                case "fame" -> {
                    int v = number(key, value, Short.MIN_VALUE, Short.MAX_VALUE);
                    writes.add(() -> stat.setPop(v));
                }
                case "skin" -> {
                    int v = number(key, value, 0, ItemConstants.MAX_SKIN);
                    writes.add(() -> {
                        stat.setSkin(v);
                        if (look != null) {
                            look.setSkin(v);
                        }
                    });
                }
                case "hair" -> {
                    int v = number(key, value, 0, Integer.MAX_VALUE);
                    if (!ItemConstants.isHair(v) || !rules.lookExists().test(v)) {
                        throw new BadRequestException(v + " isn't a hair id.");
                    }
                    writes.add(() -> {
                        stat.setHair(v);
                        if (look != null) {
                            look.setHair(v);
                        }
                    });
                }
                case "face" -> {
                    int v = number(key, value, 0, Integer.MAX_VALUE);
                    if (!ItemConstants.isFace(v) || !rules.lookExists().test(v)) {
                        throw new BadRequestException(v + " isn't a face id.");
                    }
                    writes.add(() -> {
                        stat.setFace(v);
                        if (look != null) {
                            look.setFace(v);
                        }
                    });
                }
                default -> throw new IllegalStateException(key);
            }
        }
        writes.forEach(Runnable::run);
        return changed;
    }

    private static long number(String field, Object value, long min, long max) {
        long parsed;
        if (value instanceof Number n && n.doubleValue() == Math.rint(n.doubleValue())) {
            parsed = n.longValue();
        } else {
            throw new BadRequestException(field + " must be a whole number.");
        }
        if (parsed < min || parsed > max) {
            throw new BadRequestException(field + " must be " + min + "-" + max + ".");
        }
        return parsed;
    }

    private static int number(String field, Object value, int min, int max) {
        return (int) number(field, value, (long) min, (long) max);
    }
}
