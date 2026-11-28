package net.swordie.ms.client.character;

import net.swordie.ms.client.Account;
import net.swordie.ms.client.character.damage.DamageSkinSaveData;
import net.swordie.ms.mockutil.MockUtil;
import net.swordie.ms.mockutil.StandInDatabase;
import org.junit.Assert;
import org.junit.Rule;
import org.junit.Test;

/** Saved damage skins are the character's own, as on GMS (two characters of one account list different skins). */
public class DamageSkinPerCharacterTest {

    @Rule
    public final StandInDatabase database = new StandInDatabase();

    @Test
    public void aSkinSavedOnOneCharacterIsNotOnItsSibling() {
        Account acc = new Account(8402, 0);
        Char first = MockUtil.createChar();
        Char second = MockUtil.createChar();
        first.setAccount(acc);
        second.setAccount(acc);

        first.saveDamageSkin(new DamageSkinSaveData(5, 2431966, false, "x"));

        Assert.assertNotNull(first.getSavedDamageSkinByItemID(2431966));
        Assert.assertNull(second.getSavedDamageSkinByItemID(2431966));
        Assert.assertEquals(CharEncoder.savedDamageSkins(first).size() - 1, CharEncoder.savedDamageSkins(second).size());
    }
}
