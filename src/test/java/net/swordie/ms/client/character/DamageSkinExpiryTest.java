package net.swordie.ms.client.character;

import org.junit.BeforeClass;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.client.Account;
import net.swordie.ms.client.character.damage.DamageSkinSaveData;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.constants.QuestConstants;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.mockutil.MockUtil;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.util.FileTime;
import net.swordie.ms.util.ResetClock;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.spy;

/** A damage skin from a "(30 Days)" item leaves the collection when its time is up, at login or on the expiry check. */
public class DamageSkinExpiryTest {
    /** Skips without the generated item and skill data (a plain `mvn package` has none). */
    @BeforeClass
    public static void needsGameData() {
        GameDataAssume.dats();
    }


    @Rule
    public final StandInDatabase database = new StandInDatabase();

    private static final long NOW = Instant.parse("2026-11-26T12:00:00Z").toEpochMilli();
    // String.wz: 14th Anniversary Damage Skin and its (30 Days) item, both skin 1341
    private static final int ANNIVERSARY_ITEM = 2438922;
    private static final int ANNIVERSARY_30_DAYS_ITEM = 2438923;
    private static final int ANNIVERSARY_SKIN = 1341;
    private static final int DEFAULT_SKIN = 0;

    private final List<Integer> sent = new ArrayList<>();
    private Char chr;
    private Quest record;

    @Before
    public void character() {
        chr = spy(MockUtil.createChar());
        doAnswer(inv -> sent.add(((OutPacket) inv.getArgument(0)).getHeader())).when(chr).write(any(OutPacket.class));
        chr.setQuestManager(new QuestManager(chr));
        chr.setAccount(new Account(8404, 0));
        record = new Quest(QuestConstants.DAMAGE_SKIN, QuestStatus.Started);
        chr.getQuestManager().addQuest(record);
        sent.clear();
    }

    private DamageSkinSaveData saved(int itemId, Long expireMillis) {
        DamageSkinSaveData skin = new DamageSkinSaveData(ANNIVERSARY_SKIN, itemId, false, "");
        if (expireMillis != null) {
            skin.setDateExpire(FileTime.fromEpochMillis(expireMillis));
        }
        chr.saveDamageSkin(skin);
        return skin;
    }

    private static int op(OutHeader header) {
        return header.getValue();
    }

    private void apply(DamageSkinSaveData skin) {
        chr.setDamageSkin(skin);
        record.setQrValue(String.valueOf(skin.getDamageSkinID()));
    }

    @Test
    public void anAppliedSkinWhoseTimeIsUpGoesBackToTheDefault() {
        apply(saved(ANNIVERSARY_30_DAYS_ITEM, NOW - 1));

        chr.removeExpiredDamageSkins(NOW, true);

        assertNull(chr.getSavedDamageSkinByItemID(ANNIVERSARY_30_DAYS_ITEM));
        assertEquals(DEFAULT_SKIN, chr.getDamageSkin().getDamageSkinID());
        assertEquals(String.valueOf(DEFAULT_SKIN), record.getQRValue());
        assertTrue(sent.contains(op(OutHeader.DAMAGE_SKIN_SAVE_RESULT)));
        assertTrue(sent.contains(op(OutHeader.SET_DAMAGE_SKIN)));
    }

    @Test
    public void aSkinWithTimeLeftStays() {
        DamageSkinSaveData skin = saved(ANNIVERSARY_30_DAYS_ITEM, NOW + 1);
        apply(skin);

        chr.removeExpiredDamageSkins(NOW, true);

        assertNotNull(chr.getSavedDamageSkinByItemID(ANNIVERSARY_30_DAYS_ITEM));
        assertEquals(skin, chr.getDamageSkin());
        assertEquals(List.of(), sent);
    }

    @Test
    public void aPermanentSkinNeverRunsOut() {
        saved(ANNIVERSARY_ITEM, null);

        chr.removeExpiredDamageSkins(Long.MAX_VALUE, true);

        assertNotNull(chr.getSavedDamageSkinByItemID(ANNIVERSARY_ITEM));
    }

    @Test
    public void theAppliedSkinStaysWhenAPermanentCopyIsSaved() {
        DamageSkinSaveData permanent = saved(ANNIVERSARY_ITEM, null);
        apply(saved(ANNIVERSARY_30_DAYS_ITEM, NOW - 1));

        chr.removeExpiredDamageSkins(NOW, true);

        assertNull(chr.getSavedDamageSkinByItemID(ANNIVERSARY_30_DAYS_ITEM));
        assertEquals(permanent, chr.getDamageSkin());
        assertEquals(String.valueOf(ANNIVERSARY_SKIN), record.getQRValue());
    }

    @Test
    public void anExpiredSkinThatIsNotAppliedOnlyLeavesTheCollection() {
        saved(ANNIVERSARY_30_DAYS_ITEM, NOW - 1);
        apply(chr.getSavedDamageSkinBySkinID(DEFAULT_SKIN));

        chr.removeExpiredDamageSkins(NOW, true);

        assertNull(chr.getSavedDamageSkinByItemID(ANNIVERSARY_30_DAYS_ITEM));
        assertEquals(List.of(op(OutHeader.DAMAGE_SKIN_SAVE_RESULT)), sent);
    }

    @Test
    public void atLoginARecordedSkinWhoseTimeIsUpIsNotApplied() {
        saved(ANNIVERSARY_30_DAYS_ITEM, ResetClock.millis() - 1000);
        record.setQrValue(String.valueOf(ANNIVERSARY_SKIN));

        chr.initDamageSkin();

        assertNull(chr.getSavedDamageSkinByItemID(ANNIVERSARY_30_DAYS_ITEM));
        assertEquals(DEFAULT_SKIN, chr.getDamageSkin().getDamageSkinID());
        assertEquals(String.valueOf(DEFAULT_SKIN), record.getQRValue());
        assertEquals(List.of(), sent);
    }

    @Test
    public void applyingASavedTimedSkinKeepsItsEnd() {
        saved(ANNIVERSARY_30_DAYS_ITEM, NOW + 1);

        chr.setDamageSkin(ANNIVERSARY_30_DAYS_ITEM);

        assertEquals(NOW + 1, chr.getDamageSkin().getDateExpire().toMillis());
    }
}
