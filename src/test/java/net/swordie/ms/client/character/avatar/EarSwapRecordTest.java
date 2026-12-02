package net.swordie.ms.client.character.avatar;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.mockutil.StandInDatabase;
import org.junit.Assert;
import org.junit.Rule;
import org.junit.Test;

/** The ear record value read back the way the client reads it (272.1 0x1407f7d30) gives the chosen ears. */
public class EarSwapRecordTest {

    @Rule public StandInDatabase database = new StandInDatabase();

    private static final int[] JOBS = {100, 2312, 15212, 15500, 15112, 15412};

    private static int clientEars(int job, int stored) {
        int own = EarStyle.defaultEar(job).ordinal();
        if (own != 0) {
            if (own == stored) {
                return 0;
            }
            if (stored == 0) {
                return own;
            }
        }
        return stored;
    }

    @Test
    public void everyChoiceReadsBack() {
        for (int job : JOBS) {
            for (EarStyle ear : new EarStyle[]{EarStyle.Normal, EarStyle.Elf, EarStyle.Flora, EarStyle.Flora2}) {
                Assert.assertEquals(job + " " + ear, ear.ordinal(), clientEars(job, EarStyle.swapValue(job, ear)));
            }
        }
    }

    @Test
    public void ownEarsAreZero() {
        Assert.assertEquals(0, EarStyle.swapValue(2312, EarStyle.Elf));
        Assert.assertEquals(1, EarStyle.swapValue(2312, EarStyle.Normal));
        Assert.assertEquals(2, EarStyle.swapValue(100, EarStyle.Flora));
    }

    private static Char player(int job, EarStyle ear) {
        Char chr = new Char();
        chr.setAvatarData(new AvatarData());
        chr.getAvatarData().setCharacterStat(new CharacterStat(true));
        chr.getAvatarData().getCharacterStat().setJob(job);
        AvatarLook look = new AvatarLook(true);
        look.setEarStyle(ear);
        chr.getAvatarData().setAvatarLook(look);
        chr.setQuestManager(new QuestManager(chr));
        return chr;
    }

    @Test
    public void loginWritesRecordForSavedElfEars() {
        GameDataAssume.wz();
        Char chr = player(100, EarStyle.Elf);
        EarStyle.syncRecord(chr);
        Assert.assertEquals("1", chr.getQuestManager().getQuestById(EarStyle.RECORD).getProperty(EarStyle.SWAP_KEY));
    }

    @Test
    public void loginWritesNothingForDefaultEars() {
        Char plain = player(100, EarStyle.Normal);
        EarStyle.syncRecord(plain);
        Assert.assertNull(plain.getQuestManager().getQuestById(EarStyle.RECORD));
        Char mercedes = player(2312, EarStyle.Elf);
        EarStyle.syncRecord(mercedes);
        Assert.assertNull(mercedes.getQuestManager().getQuestById(EarStyle.RECORD));
    }
}
