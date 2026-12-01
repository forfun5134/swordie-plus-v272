# For the Sake of Demon Science. Also called from Zarak's orb menu.
QUEST_ID = 62035
DEMON_MASK_MOUNT = 2434618

if not sm.hasQuestCompleted(QUEST_ID) and all(
        sm.hasQuestCompleted(quest_id) for quest_id in range(62024, QUEST_ID)):
    sm.setSpeakerType(3)
    sm.setParam(37)
    sm.setColor(1)
    sm.setInnerOverrideSpeakerTemplateID(9310597)
    if not sm.canHold(DEMON_MASK_MOUNT):
        sm.sendSayOkay("Make room in your Use inventory for your reward.")
    else:
        sm.sendNext("The orbs you've gathered have proven invaluable. Here, take this. You've earned it!")
        if sm.canHold(DEMON_MASK_MOUNT) and not sm.hasQuestCompleted(QUEST_ID) and sm.completeQuestNoCheck(QUEST_ID):
            sm.giveItem(DEMON_MASK_MOUNT)
            sm.setSpeakerType(4)
            sm.setSpeakerID(9310597)
            sm.sendSay("Perhaps we'll meet again, if it's meant to be. Farewell!")
            sm.playExclSoundWithDownBGM("Field.img/masteryBook/EnchantSuccess", 100)
