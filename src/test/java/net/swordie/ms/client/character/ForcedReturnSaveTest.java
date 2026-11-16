package net.swordie.ms.client.character;

import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.constants.GameConstants;
import net.swordie.ms.loaders.containerclasses.FieldInfo;
import net.swordie.ms.world.field.Field;
import org.junit.Assert;
import org.junit.Test;

/** A stop saves a character in a party quest or boss map at that map's forced return, as logging out does. */
public class ForcedReturnSaveTest {

    private static final int POISON_HAZE_STAGE_1 = 930000100, POISON_HAZE_EXIT = 930000800, HENESYS = 100000000;

    private static Field field(int id, int forcedReturn) {
        var info = new FieldInfo(id);
        info.setForcedReturn(forcedReturn);
        return new Field(id) {
            @Override
            public FieldInfo getInfo() {
                return info;
            }
        };
    }

    private static Char player() {
        Char chr = new Char();
        chr.setAvatarData(new AvatarData());
        chr.getAvatarData().setCharacterStat(new CharacterStat(true));
        return chr;
    }

    @Test
    public void aPartyQuestStageIsSavedAsItsExit() {
        Char chr = player();
        chr.setField(field(POISON_HAZE_STAGE_1, POISON_HAZE_EXIT));
        chr.leaveForcedReturnMap(chr.getField());
        Assert.assertEquals(POISON_HAZE_EXIT, chr.getFieldID());
    }

    @Test
    public void aMapWithoutAForcedReturnIsKept() {
        Char chr = player();
        chr.setField(field(HENESYS, GameConstants.NO_MAP_ID));
        chr.leaveForcedReturnMap(chr.getField());
        Assert.assertEquals(HENESYS, chr.getFieldID());
    }
}
