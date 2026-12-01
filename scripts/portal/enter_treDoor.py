# Tyrant's Castle: the door to Treglow's Laboratory (401052200), where Magnus's guardian Treglow waits - the Guardians
# of Magnus daily (31732) needs him. Party (or solo) instance, like Velderoth's Sitting Room next door.
# Kaiser's story: after Underground Passage - B2 (31506) the door is sealed (Can't Break Through! 31507 starts with
# record 31568) until the reagent of Goodbye Seal (31510) burns the seal off (record 31569).
UNDERGROUND_PASSAGE = 38847
GOODBYE_SEAL = 38848
PURPLE_REAGENT = 4037225
RED_REAGENT = 4037226
PURPLE_NEEDED = 30
RED_NEEDED = 20
BOX_THOUGHT = 2
DOOR_KEY = "door"
if sm.hasQuest(UNDERGROUND_PASSAGE) or sm.hasQuest(GOODBYE_SEAL):
    sm.setSpeakerType(3)
    sm.setParam(BOX_THOUGHT)
    sm.setColor(0)
    if sm.hasQuest(UNDERGROUND_PASSAGE):
        sm.setQuestEx(UNDERGROUND_PASSAGE, DOOR_KEY, "1")
        sm.sendNext("#b(I push the door as hard as I can, but it doesn't budge. It seems to be sealed with strong chemicals. There's a smoky odor coming from inside.)")
        sm.sendSay("#b(Let's report to Edea.)")
        sm.sendSayOkay("#r#e(You can't enter the laboratory while the Underground Passage quest is in progress. Please try again after completing the relevant quest.)")
    elif sm.getQuestEx(GOODBYE_SEAL, DOOR_KEY) == "1":
        sm.sendSayOkay("#b(I think I can open the door! But I should report to Edea before I go in.)")
    else:
        sm.sendNext("#b(The door sealed with powerful chemicals. As Edea said, pour the Purple Reagent and Red Reagent in a 3:2 ratio.)#k")
        if sm.hasItem(PURPLE_REAGENT, PURPLE_NEEDED) and sm.hasItem(RED_REAGENT, RED_NEEDED):
            sm.consumeItem(PURPLE_REAGENT, PURPLE_NEEDED)
            sm.consumeItem(RED_REAGENT, RED_NEEDED)
            sm.setQuestEx(GOODBYE_SEAL, DOOR_KEY, "1")
            sm.sendSay("#b(The door is bubbling! It smells terrible!)#k")
            sm.sendSay("#b(It's creaking... Does that mean it worked?)")
            sm.sendSayOkay("#b(I think I can open the door! But I should report to Edea before I go in.)")
        else:
            sm.sendSay("#b(Maybe that's not enough? I thought it was 30 of the Purple Reagent and 20 of the Red Reagent... I should check my inventory.)#k")
else:
    SEALED = sm.hasQuestCompleted(31506) and not sm.hasQuestCompleted(31510) and not sm.hasQuest(31510)
    if sm.hasQuest(31510) and sm.getQRValue(31569) != "1":
        sm.setPlayerAsSpeaker()
        sm.sendNext("The seal on the door just melted... and so did the doorknob... and some of the door. I should tell #b#p3001100##k.")
        sm.setQRValue(31569, "1")
    elif SEALED:
        if sm.getQRValue(31568) != "1":
            sm.setQRValue(31568, "1")
        sm.chatScript("Treglow's Laboratory is sealed with some kind of power.")
    else:
        if sm.getParty() is None:
            sm.createSoloParty()
        if not sm.isPartyLeader():
            sm.sendSayOkay("Please have your party leader enter if you wish to face Treglow.")
        elif sm.checkParty():
            sm.warpInstanceIn(401052200, 0, True)
sm.dispose()
