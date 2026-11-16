package net.swordie.webapi.dto;

import com.fasterxml.jackson.databind.ObjectMapper;
import net.swordie.ms.client.character.avatar.AvatarLook;
import org.junit.Assert;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** The look a website draws: ids only, slots as the look packet fills them. */
public class CharacterLookTest {

    private static final int HAT = 1002140;
    private static final int CASH_HAT = 1005000;
    private static final int OVERALL = 1052075;
    private static final int FEMALE_TOP = 1041002;
    private static final int SWORD = 1302000;
    private static final int CASH_WEAPON = 1702000;

    private static AvatarLook look(int job, Integer... equips) {
        AvatarLook al = new AvatarLook(true);
        al.setGender(0);
        al.setSkin(2);
        al.setFace(20000);
        al.setHair(30000);
        al.setJob(job);
        al.setHairEquips(new ArrayList<>(List.of(equips)));
        return al;
    }

    @Test
    public void plainLook() {
        AvatarLook al = look(112, HAT, OVERALL, SWORD);
        al.setWeaponId(SWORD);
        Map<String, Object> json = CharacterLook.of(al);
        Assert.assertEquals(0, json.get("gender"));
        Assert.assertEquals(2, json.get("skin"));
        Assert.assertEquals(20000, json.get("face"));
        Assert.assertNull(json.get("faceMix"));
        Assert.assertEquals(30000, json.get("hair"));
        Assert.assertNull(json.get("hairMix"));
        Assert.assertEquals(112, json.get("job"));
        Assert.assertEquals(Map.of(1, HAT, 5, OVERALL, 11, SWORD), json.get("equips"));
        Assert.assertEquals(SWORD, json.get("weapon"));
        Assert.assertEquals(0, json.get("cashWeapon"));
        Assert.assertEquals(false, json.get("elfEars"));
        Assert.assertEquals(0, json.get("faceMark"));
    }

    @Test
    public void hairMixColourIsSent() {
        AvatarLook al = look(112);
        al.setHairMix(0, 3, 50);
        Assert.assertEquals(Map.of("color", 3, "percent", 50), CharacterLook.of(al).get("hairMix"));
        Assert.assertEquals(30000, CharacterLook.of(al).get("hair"));
    }

    @Test
    public void cashItemsCoverNormalOnes() {
        AvatarLook al = look(112, HAT, CASH_HAT, SWORD);
        al.setWeaponId(SWORD);
        al.setWeaponStickerId(CASH_WEAPON);
        Map<String, Object> json = CharacterLook.of(al);
        Assert.assertEquals(Map.of(1, CASH_HAT, 11, CASH_WEAPON), json.get("equips"));
        Assert.assertEquals(SWORD, json.get("weapon"));
        Assert.assertEquals(CASH_WEAPON, json.get("cashWeapon"));
    }

    @Test
    public void itemsTheLookCantWearAreLeftOut() {
        Map<String, Object> json = CharacterLook.of(look(112, FEMALE_TOP, 0, HAT));
        Assert.assertEquals(Map.of(1, HAT), json.get("equips"));
    }

    @Test
    public void demonMarkIsTheFaceMark() {
        AvatarLook al = look(3112);
        al.setDemonSlayerDefFaceAcc(1012280);
        Assert.assertEquals(1012280, CharacterLook.of(al).get("faceMark"));
    }

    @Test
    public void slotsAreJsonObjectKeys() throws Exception {
        AvatarLook al = look(112, HAT, SWORD);
        al.setWeaponId(SWORD);
        String json = new ObjectMapper().writeValueAsString(CharacterLook.of(al).get("equips"));
        Assert.assertEquals("{\"1\":" + HAT + ",\"11\":" + SWORD + "}", json);
    }
}
