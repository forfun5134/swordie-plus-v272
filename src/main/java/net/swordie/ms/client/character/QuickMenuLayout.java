package net.swordie.ms.client.character;

import net.swordie.ms.client.Account;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.db.DatabaseException;
import net.swordie.ms.loaders.QuestData;
import net.swordie.orm.dao.QuestDao;
import net.swordie.orm.dao.SworDaoFactory;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.ArrayList;
import java.util.List;

/**
 * The HUD Quick Menu (hub) icons. The Quick Menu's Save sends In 1964 (0x145a160f0); the client rebuilds the hub from
 * quest-ex RECORD, properties "0".."8" (an icon kind, -1 = empty), each time the hub is shown (0x142332530), and falls
 * back to its defaults when none is set. Kept per character; "Apply to All Characters" writes every character of the
 * account.
 */
// Contributed by Twoal (from the Discord).
public final class QuickMenuLayout {

    private static final Logger log = LogManager.getLogger();
    private static final QuestDao questDao = (QuestDao) SworDaoFactory.getByClass(Quest.class);

    public static final int RECORD = 1955;
    public static final int SLOTS = 9;

    /** In 1964: the icon kinds in slot order, and whether they go to every character of the account. */
    public record Request(boolean applyToAll, List<Integer> kinds) {
        public Request {
            kinds = List.copyOf(kinds);
        }
    }

    private QuickMenuLayout() {
    }

    /**
     * Stores the layout on the character and, with applyToAll, on the account's other characters (in memory, and
     * their record saved now: they aren't saved again until the account is).
     *
     * @return the character's record, to send back
     */
    public static Quest save(Char chr, Request request) {
        Quest q = write(chr.getQuestManager(), request.kinds());
        for (Char other : writeOthers(chr, request)) {
            try {
                questDao.saveOrUpdate(other.getQuestManager(), List.of(other.getQuestManager().getQuestById(RECORD)));
            } catch (DatabaseException e) {
                log.error(String.format("Quick Menu layout from character %d not saved for character %d",
                        chr.getId(), other.getId()), e);
            }
        }
        return q;
    }

    /** @return the account's other characters given the layout (none without applyToAll) */
    static List<Char> writeOthers(Char chr, Request request) {
        Account account = chr.getAccount();
        List<Char> written = new ArrayList<>();
        if (!request.applyToAll() || account == null) {
            return written;
        }
        for (Char other : account.getCharacters()) {
            if (other != null && other.getId() != chr.getId() && other.getQuestManager() != null) {
                write(other.getQuestManager(), request.kinds());
                written.add(other);
            }
        }
        return written;
    }

    /** Sets the record's slot properties, keeping its other properties. */
    static Quest write(QuestManager qm, List<Integer> kinds) {
        Quest q = qm.getQuestById(RECORD);
        if (q == null) {
            // not through addQuest: it would start the quest (rewards, packets) on a character that isn't playing
            q = QuestData.createQuestFromId(RECORD);
            qm.getQuests().put(RECORD, q);
        }
        q.convertQRValueToProperties();
        for (int i = 0; i < kinds.size(); i++) {
            q.setProperty(String.valueOf(i), kinds.get(i));
        }
        return q;
    }
}
