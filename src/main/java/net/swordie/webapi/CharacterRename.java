package net.swordie.webapi;

import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.ClientErrorException;
import jakarta.ws.rs.core.Response;
import net.swordie.ms.Server;
import net.swordie.ms.ServerConstants;
import net.swordie.ms.client.character.EconomicTransaction;
import net.swordie.ms.client.guild.Guild;
import net.swordie.ms.client.guild.GuildMember;
import net.swordie.ms.connection.db.DatabaseManager;
import net.swordie.ms.constants.GameConstants;
import net.swordie.ms.loaders.ForbiddenWordsData;
import net.swordie.ms.world.World;
import net.swordie.webapi.dto.AccountCharacters;
import net.swordie.orm.connection.HikariCPDataSource;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.BooleanSupplier;
import java.util.function.IntPredicate;
import java.util.function.LongSupplier;
import java.util.function.Predicate;

public final class CharacterRename {

    public static final Object NAME_LOCK = new Object();
    public static final String RECENT = "This character was renamed recently.";
    private static final long DAY_MS = 24L * 60 * 60 * 1000;

    public record Target(int id, int userId, String name, Long lastRename) {
    }

    public interface Store {
        Target find(int charId);

        boolean nameTaken(String name, int exceptCharId);

        void rename(Target chr, String name, long now, int cost, long renamedBefore, BooleanSupplier online);
    }

    public record Rules(int cooldownDays, int cost, Predicate<String> forbidden) {
        public static Rules ofSettings() {
            return new Rules(ServerConstants.WEB_RENAME_COOLDOWN_DAYS, ServerConstants.WEB_RENAME_COST_MAPLE_POINTS,
                    ForbiddenWordsData::isForbiddenIGN);
        }
    }

    private final Store store;
    private final Rules rules;
    private final LongSupplier clock;
    private final IntPredicate loginOnline;

    public CharacterRename(Store store, Rules rules, LongSupplier clock, IntPredicate loginOnline) {
        this.store = store;
        this.rules = rules;
        this.clock = clock;
        this.loginOnline = loginOnline;
    }

    public static CharacterRename live() {
        return new CharacterRename(new DbStore(), Rules.ofSettings(), System::currentTimeMillis, Sessions::online);
    }

    public Target find(int charId) {
        return store.find(charId);
    }

    public Map<String, Object> rename(Target chr, Object value) {
        String name = value instanceof String s ? s.trim() : "";
        if (!GameConstants.isValidName(name) || rules.forbidden().test(name)) {
            throw new BadRequestException("Names are 4-13 letters or numbers and can't use blocked words.");
        }
        if (name.equals(chr.name())) {
            throw new BadRequestException("That is already the character's name.");
        }
        long now = clock.getAsLong();
        long cooldown = Math.max(0, rules.cooldownDays()) * DAY_MS;
        if (chr.lastRename() != null && now - chr.lastRename() < cooldown) {
            throw new ClientErrorException(RECENT + " The next rename is possible from "
                    + Instant.ofEpochMilli(chr.lastRename() + cooldown) + ".", Response.Status.CONFLICT);
        }
        int cost = Math.max(0, rules.cost());
        synchronized (NAME_LOCK) {
            if (store.nameTaken(name, chr.id())) {
                throw new ClientErrorException("That name is taken.", Response.Status.CONFLICT);
            }
            CharacterEdit.requireOffline(loginOnline.test(chr.userId()));
            store.rename(chr, name, now, cost, now - cooldown, () -> loginOnline.test(chr.userId()));
        }
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("id", chr.id());
        res.put("oldName", chr.name());
        res.put("name", name);
        res.put("maplePointsCharged", cost);
        res.put("nextRenameFrom", Instant.ofEpochMilli(now + cooldown).toString());
        return res;
    }

    static final class DbStore implements Store {

        @Override
        public Target find(int charId) {
            var rows = DatabaseManager.queryRows("SELECT c.id AS id, c.userid AS userId, cs.name AS name, "
                    + "c.lastrename AS lastRename " + AccountCharacters.CHAR_STATS
                    + "WHERE c.id = ?", charId);
            if (rows.isEmpty()) {
                return null;
            }
            var row = rows.get(0);
            return new Target(((Number) row.get("id")).intValue(),
                    row.get("userId") instanceof Number n ? n.intValue() : 0, String.valueOf(row.get("name")),
                    row.get("lastRename") instanceof Number n ? n.longValue() : null);
        }

        @Override
        public boolean nameTaken(String name, int exceptCharId) {
            return DatabaseManager.count("SELECT COUNT(*) " + AccountCharacters.CHAR_STATS
                    + "WHERE LOWER(cs.name) = LOWER(?) AND c.id <> ?", name, exceptCharId) > 0;
        }

        @Override
        public void rename(Target chr, String name, long now, int cost, long renamedBefore, BooleanSupplier online) {
            try (Connection c = HikariCPDataSource.getConnection()) {
                c.setAutoCommit(false);
                try {
                    if (EconomicTransaction.update(c, "UPDATE characters SET lastrename = ? WHERE id = ? "
                            + "AND (lastrename IS NULL OR lastrename <= ?)", now, chr.id(), renamedBefore) != 1) {
                        throw new ClientErrorException(RECENT, Response.Status.CONFLICT);
                    }
                    if (cost > 0 && EconomicTransaction.update(c, "UPDATE users SET maplePoints = "
                            + "COALESCE(maplePoints, 0) - ? WHERE id = ? AND COALESCE(maplePoints, 0) >= ?", cost,
                            chr.userId(), cost) != 1) {
                        throw new ClientErrorException("Not enough Maple Points: a rename costs " + cost + ".",
                                Response.Status.CONFLICT);
                    }
                    if (EconomicTransaction.update(c, "UPDATE characterstats cs INNER JOIN avatardata ad "
                            + "ON ad.characterstat = cs.id INNER JOIN characters c ON c.avatardata = ad.id "
                            + "SET cs.name = ? WHERE c.id = ?", name, chr.id()) != 1) {
                        throw new IllegalStateException("No stats row for character " + chr.id());
                    }
                    EconomicTransaction.update(c, "UPDATE guildmembers SET name = ? WHERE charid = ?", name, chr.id());
                    CharacterEdit.requireOffline(online.getAsBoolean());
                    c.commit();
                } catch (SQLException | RuntimeException e) {
                    c.rollback();
                    throw e;
                }
            } catch (SQLException e) {
                throw new IllegalStateException("Could not rename character " + chr.id(), e);
            }
            renameGuildMember(chr.id(), name);
        }

        private static void renameGuildMember(int charId, String name) {
            for (World world : Server.getInstance().getWorlds()) {
                for (Guild guild : world.getGuilds().values()) {
                    GuildMember member = guild.getMemberByCharID(charId);
                    if (member != null) {
                        member.setName(name);
                    }
                }
            }
        }
    }
}
