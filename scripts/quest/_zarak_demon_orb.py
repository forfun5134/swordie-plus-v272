DEMON_ORB_QUESTS = range(62024, 62035)
ZARAK_BOX = 2434666


def demon_orb_item(quest_id):
    return 4034726 + (quest_id - 62024)


def turn_in_demon_orb(sm, quest_id):
    sm.setSpeakerType(3)
    sm.setParam(37)
    sm.setColor(1)
    sm.setInnerOverrideSpeakerTemplateID(9310597)
    if not sm.hasQuest(quest_id) or not sm.isComplete(quest_id):
        sm.chat("Bring Zarak the demon orb you agreed to collect.")
        return

    sm.sendNext("Hey. You have the orb I asked for?")
    if not sm.canHold(ZARAK_BOX):
        sm.sendSayOkay("Make room in your Use inventory for your reward.")
        return
    if not sm.completeQuest(quest_id):
        return

    # These quests' turn-in rewards are supplied by the conversation.
    orb = demon_orb_item(quest_id)
    sm.consumeItem(orb)
    sm.giveExp(1515339)
    sm.giveItem(ZARAK_BOX)
    sm.setSpeakerType(4)
    sm.setSpeakerID(9310597)
    sm.sendSay("Oh yeah, this'll help with my research. Come to me, demon orb.")
    sm.playExclSoundWithDownBGM("Field.img/masteryBook/EnchantSuccess", 100)


# shaolin_collector.py loads the functions above under Zarak's NPC id; the quests run the turn-in.
if parentID in DEMON_ORB_QUESTS:
    turn_in_demon_orb(sm, parentID)
