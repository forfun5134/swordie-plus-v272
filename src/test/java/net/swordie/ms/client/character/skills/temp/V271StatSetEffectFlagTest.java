package net.swordie.ms.client.character.skills.temp;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.jobs.Job;
import net.swordie.ms.client.jobs.legend.Evan;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.WvsContext;
import org.junit.Assert;
import org.junit.Test;

import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.*;
import static org.mockito.Mockito.mock;

/**
 * The stat set's fifth tail byte as GMS sends it: per source skill (resources/data/stat-set-without-effect.tsv), per
 * group of stats where a cast sends several sets (stat-set-without-effect-by-stats.tsv).
 */
public class V271StatSetEffectFlagTest {

    private static final int MORPH_ITEM = 2210266;
    private static final int MORPH_ID = 328;
    private static final int HOLY_SYMBOL = 2311003;
    private static final int SKILL_WITHOUT_GMS_SAMPLE = 155001100;
    private static final int TERM_SECONDS = 30;
    /** After the flag: two fixed bytes, the silent byte, an int, the count byte and the closing int. */
    private static final int BYTES_AFTER_FLAG = 2 + 1 + 4 + 1 + 4;

    private static TemporaryStatManager tsm() {
        return new TemporaryStatManager(mock(Char.class));
    }

    private static int flag(OutPacket packet, boolean movingByte) {
        byte[] data = packet.getData();
        return data[data.length - BYTES_AFTER_FLAG - (movingByte ? 1 : 0) - 1];
    }

    private static Option option(int value, int skillId) {
        return new Option(value, skillId, TERM_SECONDS);
    }

    @Test
    public void itemMorphKeepsTheEffect() {
        TemporaryStatManager tsm = tsm();
        tsm.putCharacterStatValue(Morph, new Option(MORPH_ID, -MORPH_ITEM, 0), true);
        Assert.assertEquals(0, flag(WvsContext.temporaryStatSet(tsm), true));
    }

    @Test
    public void morphOfASkillWithoutGmsSampleKeepsTheEffect() {
        TemporaryStatManager tsm = tsm();
        tsm.putCharacterStatValue(Morph, option(MORPH_ID, SKILL_WITHOUT_GMS_SAMPLE), true);
        Assert.assertEquals(0, flag(WvsContext.temporaryStatSet(tsm), true));
    }

    @Test
    public void skillWithoutGmsSampleGoesByItsStats() {
        TemporaryStatManager tsm = tsm();
        tsm.putCharacterStatValue(IceAura, option(1, SKILL_WITHOUT_GMS_SAMPLE), true);
        Assert.assertEquals(1, flag(WvsContext.temporaryStatSet(tsm), false));
    }

    @Test
    public void skillGmsFlagsSkipsTheEffect() {
        TemporaryStatManager tsm = tsm();
        tsm.putCharacterStatValue(IndieDamR, option(1, Job.ELEMENTALISM_LINK), true);
        Assert.assertEquals(1, flag(WvsContext.temporaryStatSet(tsm), false));
    }

    @Test
    public void skillGmsSendsPlainKeepsTheEffect() {
        TemporaryStatManager tsm = tsm();
        tsm.putCharacterStatValue(HolySymbol, option(1, HOLY_SYMBOL), true);
        Assert.assertEquals(0, flag(WvsContext.temporaryStatSet(tsm), false));
    }

    @Test
    public void indieOptionSentBeforeDoesNotFlagALaterSet() {
        TemporaryStatManager tsm = tsm();
        tsm.putCharacterStatValue(IndieDamR, option(1, Job.ELEMENTALISM_LINK), true);
        WvsContext.temporaryStatSet(tsm);
        tsm.putCharacterStatValue(IndieDamR, option(1, HOLY_SYMBOL), true);
        Assert.assertEquals(0, flag(WvsContext.temporaryStatSet(tsm), false));
    }

    @Test
    public void groupOfStatsGmsSendsPlainOverridesItsSkill() {
        TemporaryStatManager flagged = tsm();
        flagged.putCharacterStatValue(IndieNotDamaged, option(1, Evan.DRAGON_MASTER), true);
        Assert.assertEquals(1, flag(WvsContext.temporaryStatSet(flagged), false));

        TemporaryStatManager plain = tsm();
        plain.putCharacterStatValue(IndieNotDamaged, option(1, Evan.DRAGON_MASTER), true);
        plain.putCharacterStatValue(IndieFloating, option(1, Evan.DRAGON_MASTER), true);
        Assert.assertEquals(0, flag(WvsContext.temporaryStatSet(plain), false));
    }
}
