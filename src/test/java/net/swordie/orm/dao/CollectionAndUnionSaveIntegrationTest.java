package net.swordie.orm.dao;

import net.swordie.ms.client.character.MonsterCollection;
import net.swordie.ms.client.character.union.Union;
import net.swordie.ms.client.character.union.UnionBoard;
import net.swordie.ms.client.character.union.UnionMember;
import net.swordie.ms.mockutil.HeroicTestDatabase;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.Assert.*;

/** A save writes a monster collection's and a Legion board's rows only when they changed, and the rows stay right. */
public class CollectionAndUnionSaveIntegrationTest {
    @Rule public HeroicTestDatabase db = new HeroicTestDatabase();

    private static final int COLLECTION_ID = 90951;
    private static final long UNION_ID = 90951, BOARD_ID = 90951;
    private static final int CHAR_A = 90952, CHAR_B = 90953;

    @Before public void clean() throws Exception {
        db.sql("DELETE FROM monster_collection_mobs WHERE collectionid=" + COLLECTION_ID,
                "REPLACE INTO monster_collections(id) VALUES(" + COLLECTION_ID + ")",
                "DELETE FROM unionmembers WHERE unionboardid=" + BOARD_ID,
                "DELETE FROM unionboards WHERE id=" + BOARD_ID,
                "REPLACE INTO unions(id, activepreset) VALUES(" + UNION_ID + ", 0)",
                "INSERT INTO unionboards(id, unionid) VALUES(" + BOARD_ID + ", " + UNION_ID + ")");
    }

    private List<List<Object>> mobRows() throws Exception {
        try (var con = db.open()) {
            return HeroicTestDatabase.rows(con, "SELECT id, mobid FROM monster_collection_mobs WHERE collectionid="
                    + COLLECTION_ID + " ORDER BY mobid");
        }
    }

    private List<List<Object>> memberRows() throws Exception {
        try (var con = db.open()) {
            return HeroicTestDatabase.rows(con, "SELECT id, charid, gridpos FROM unionmembers WHERE unionboardid="
                    + BOARD_ID + " ORDER BY charid");
        }
    }

    private static MonsterCollection collection() {
        var mc = new MonsterCollection();
        mc.setId(COLLECTION_ID);
        return mc;
    }

    @Test public void collectionWritesOnlyTheMobsThatChanged() throws Exception {
        var dao = new MonsterCollectionDao();
        var mc = collection();
        mc.setMobs(new HashSet<>(Set.of(100100, 100101, 100120)));
        dao.saveOrUpdate(mc);
        var first = mobRows();
        assertEquals(3, first.size());

        dao.saveOrUpdate(mc);
        assertEquals(first, mobRows());

        mc.getMobs().remove(100100);
        mc.getMobs().add(100130);
        dao.saveOrUpdate(mc);
        var changed = mobRows();
        assertEquals(List.of(100101, 100120, 100130), changed.stream().map(r -> ((Number) r.get(1)).intValue()).toList());
        assertEquals(first.get(1), changed.get(0));
        assertEquals(first.get(2), changed.get(1));
    }

    @Test public void collectionLoadedFromTheDatabaseIsNotRewritten() throws Exception {
        var dao = new MonsterCollectionDao();
        var mc = collection();
        mc.setMobs(new HashSet<>(Set.of(100100, 100101)));
        dao.saveOrUpdate(mc);
        var saved = mobRows();

        var reloaded = collection();
        assertEquals(Set.of(100100, 100101), reloaded.getMobs());
        dao.saveOrUpdate(reloaded);
        assertEquals(saved, mobRows());

        dao.saveOrUpdate(collection());
        assertEquals(saved, mobRows());
    }

    @Test public void collectionOfManyMobsIsWrittenWhole() throws Exception {
        var dao = new MonsterCollectionDao();
        var mc = collection();
        Set<Integer> mobs = new HashSet<>();
        for (int i = 0; i < 1234; i++) {
            mobs.add(8_000_000 + i);
        }
        mc.setMobs(mobs);
        dao.saveOrUpdate(mc);
        assertEquals(1234, db.scalar("SELECT COUNT(DISTINCT mobid) FROM monster_collection_mobs WHERE collectionid=" + COLLECTION_ID));
        assertEquals(1234, db.scalar("SELECT COUNT(*) FROM monster_collection_mobs WHERE collectionid=" + COLLECTION_ID));
    }

    private static UnionBoard board() {
        var board = new UnionBoard(false);
        board.setId(BOARD_ID);
        var union = new Union();
        union.setId(UNION_ID);
        board.setUnion(union);
        return board;
    }

    private static UnionMember member(int charId, int gridPos) {
        var mem = new UnionMember();
        mem.setCharId(charId);
        mem.setType(1);
        mem.setGridPos(gridPos);
        return mem;
    }

    @Test public void unchangedLegionMembersAreNotRewritten() throws Exception {
        var dao = new UnionMemberDao();
        var board = board();
        board.setActiveMembers(new HashSet<>(Set.of(member(CHAR_A, 10), member(CHAR_B, 20))));
        dao.saveOrUpdate(board, board.getActiveMembers());
        var first = memberRows();
        assertEquals(2, first.size());

        dao.saveOrUpdate(board, board.getActiveMembers());
        assertEquals(first, memberRows());

        var reloaded = board();
        reloaded.getActiveMembers();
        dao.saveOrUpdate(reloaded, reloaded.getActiveMembers());
        assertEquals(first, memberRows());
    }

    @Test public void movedLegionMemberIsSaved() throws Exception {
        var dao = new UnionMemberDao();
        var board = board();
        var a = member(CHAR_A, 10);
        board.setActiveMembers(new HashSet<>(Set.of(a, member(CHAR_B, 20))));
        dao.saveOrUpdate(board, board.getActiveMembers());

        a.setGridPos(33);
        dao.saveOrUpdate(board, board.getActiveMembers());
        var rows = memberRows();
        assertEquals(2, rows.size());
        assertEquals(33, ((Number) rows.get(0).get(2)).intValue());
        assertEquals(20, ((Number) rows.get(1).get(2)).intValue());
    }
}
