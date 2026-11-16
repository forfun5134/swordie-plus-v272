package net.swordie.ms.constants;

import net.swordie.ms.client.jobs.Job;
import net.swordie.ms.loaders.containerclasses.FieldInfo;
import org.junit.Assert;
import org.junit.Test;

public class WaitingRoomCooldownTest {

    @Test
    public void waitingRoomIsTheMapScript() {
        FieldInfo room = new FieldInfo(401060400);
        room.setOnUserEnter(FieldConstants.WAITING_ROOM_ENTER_SCRIPT);
        FieldInfo town = new FieldInfo(401060000);
        town.setOnUserEnter("missionCheckForBmWeapon2");
        Assert.assertTrue(FieldConstants.isBossWaitingRoom(room));
        Assert.assertFalse(FieldConstants.isBossWaitingRoom(town));
        Assert.assertFalse(FieldConstants.isBossWaitingRoom(null));
    }

    @Test
    public void waitingRoomLeavesOnlyTheNamedCooldowns() {
        Assert.assertTrue(SkillConstants.isKeptOnWaitingRoomEntry(Job.DECENT_HYPER_BODY_V));
        Assert.assertTrue(SkillConstants.isKeptOnWaitingRoomEntry(Job.ERDA_SHOWER));
        Assert.assertTrue(SkillConstants.isKeptOnWaitingRoomEntry(Job.WEAPON_AURA));
        Assert.assertFalse(SkillConstants.isKeptOnWaitingRoomEntry(Job.DECENT_HOLY_SYMBOL));
        Assert.assertFalse(SkillConstants.isKeptOnWaitingRoomEntry(Job.DECENT_HOLY_FOUNTAIN));
    }
}
