package net.swordie.ms.client.character;

import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.util.FileTime;
import net.swordie.orm.connection.HikariCPDataSource;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Whether a character is offered the Heroic Gift Box, from its account's progress in the world (one ledger per login
 * and world, {@link HeroicGiftTransaction}). GMS v272's Event List entry (event-list-272.tsv, id 36) shows while quest
 * 501044 is not started, so a character that can't take the account's next step gets the quest completed, and gets it
 * back when it can.
 */
public final class HeroicGiftOffer {
    private static final Logger log = LogManager.getLogger(HeroicGiftOffer.class);

    private static final String DELETED = "a deleted character";
    private static final String NEXT_LEVEL = "The next Heroic box opens at Lv. %d.";
    private static final String CLAIMED_NEXT_LEVEL = "The next box opens at Lv. %d.";
    private static final String CLAIMED_BY = "This world's earlier Heroic boxes were claimed by %s. ";
    private static final String ALL_CLAIMED_BY = "This world's Heroic boxes were all claimed by %s.";
    private static final String OPEN_YOURS = "Open your Heroic Gift Box <Stage %d> first.";
    private static final String OPEN_THEIRS = "%s collected Heroic Gift Box <Stage %d>: open it first.";

    private HeroicGiftOffer() {
    }

    /** One row of the account's ledger: a stage's box collected (acquisition) or used. */
    record Claim(int stage, boolean acquisition, int characterId, String name) {
        String label() {
            return name == null ? DELETED : name;
        }
    }

    /**
     * @param nextAction the ledger's next step: stage s is collected at (s-1)*2 and used at (s-1)*2+1
     */
    record Progress(int nextAction, List<Claim> claims) {
        static final Progress NONE = new Progress(0, List.of());

        Progress {
            claims = List.copyOf(claims);
        }

        /** @return the stage the next step belongs to, or null when every box was used */
        HeroicGiftRewards.Stage nextStage() {
            int index = nextAction / 2;
            List<HeroicGiftRewards.Stage> stages = HeroicGiftRewards.stages();
            return index < stages.size() ? stages.get(index) : null;
        }

        boolean boxPending() {
            return nextAction % 2 == 1;
        }

        /** @return whether a character at that level can collect the next box now */
        boolean offers(int level) {
            HeroicGiftRewards.Stage next = nextStage();
            return nextAction == 0 || next != null && !boxPending() && level >= next.minimumLevel();
        }

        /** @return the other characters that collected boxes before the stage, in claim order */
        private String collectors(int characterId, int beforeStage) {
            Set<String> names = new LinkedHashSet<>();
            for (Claim c : claims) {
                if (c.acquisition() && c.stage() < beforeStage && c.characterId() != characterId) {
                    names.add(c.label());
                }
            }
            return String.join(", ", names);
        }

        private Claim collected(int stage) {
            return claims.stream().filter(c -> c.acquisition() && c.stage() == stage).findFirst().orElse(null);
        }

        /** @return why the character can't collect the next box, or null when the progress doesn't say */
        String reason(int characterId, int level) {
            HeroicGiftRewards.Stage next = nextStage();
            if (next == null) {
                String others = collectors(characterId, Integer.MAX_VALUE);
                return others.isEmpty() ? null : String.format(ALL_CLAIMED_BY, others);
            }
            if (boxPending()) {
                Claim box = collected(next.number());
                return box == null || box.characterId() == characterId ? String.format(OPEN_YOURS, next.number())
                        : String.format(OPEN_THEIRS, box.label(), next.number());
            }
            if (level >= next.minimumLevel()) {
                return null;
            }
            String others = collectors(characterId, next.number());
            return others.isEmpty() ? String.format(NEXT_LEVEL, next.minimumLevel())
                    : String.format(CLAIMED_BY, others) + String.format(CLAIMED_NEXT_LEVEL, next.minimumLevel());
        }
    }

    /** @return the account's progress in the character's world, or null when it couldn't be read */
    static Progress read(Char chr) {
        try (Connection con = HikariCPDataSource.getConnection()) {
            Progress res = read(con, chr.getUserId(), chr.getAccount().getWorldId());
            con.rollback();
            return res;
        } catch (SQLException | RuntimeException e) {
            log.error(String.format("Heroic gift: could not read the progress of login %d for %s (%d)",
                    chr.getUserId(), chr.getName(), chr.getId()), e);
            return null;
        }
    }

    static Progress read(Connection con, int userId, int worldId) throws SQLException {
        int next = 0;
        try (PreparedStatement ps = con.prepareStatement("SELECT next_action FROM heroic_gift_progress "
                + "WHERE user_id = ? AND world_id = ?")) {
            ps.setInt(1, userId);
            ps.setInt(2, worldId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    next = rs.getInt(1);
                }
            }
        }
        List<Claim> claims = new ArrayList<>();
        try (PreparedStatement ps = con.prepareStatement("SELECT g.stage, g.acquisition, g.recipient_character_id, "
                + "cs.name FROM heroic_gift_claims g LEFT JOIN characters c ON c.id = g.recipient_character_id "
                + "LEFT JOIN avatardata a ON a.id = c.avatardata LEFT JOIN characterstats cs ON cs.id = a.characterstat "
                + "WHERE g.user_id = ? AND g.world_id = ? ORDER BY g.stage, g.acquisition DESC")) {
            ps.setInt(1, userId);
            ps.setInt(2, worldId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    claims.add(new Claim(rs.getInt(1), rs.getBoolean(2), rs.getInt(3), rs.getString(4)));
                }
            }
        }
        return new Progress(next, claims);
    }

    /** @return why the character can't collect the account's next box, or null when the progress doesn't say */
    static String reason(Char chr) {
        Progress progress = read(chr);
        return progress == null ? null : progress.reason(chr.getId(), chr.getLevel());
    }

    /** Offers the event to the character only while it can collect the account's next box (login, level up, claim). */
    static void sync(Char chr) {
        Progress progress = read(chr);
        if (progress != null) {
            apply(chr, progress);
        }
    }

    static void apply(Char chr, Progress progress) {
        QuestManager qm = chr.getQuestManager();
        if (qm == null) {
            return;
        }
        int questId = HeroicGiftRewards.acquisitionQuestId();
        Quest quest = qm.getQuestById(questId);
        boolean hidden = quest != null && quest.getStatus() == QuestStatus.Completed;
        boolean offered = progress.offers(chr.getLevel());
        if (offered && hidden) {
            qm.removeQuest(questId);
        } else if (!offered && !hidden) {
            if (quest == null) {
                quest = new Quest(questId, QuestStatus.Completed);
                quest.setQrValue(Integer.toString(progress.nextAction() / 2));
                quest.setCompletedTime(FileTime.currentTime());
                qm.addRecord(quest);
                return;
            }
            quest.setStatus(QuestStatus.Completed);
            quest.setCompletedTime(FileTime.currentTime());
            qm.sendRecord(quest);
        }
    }
}
