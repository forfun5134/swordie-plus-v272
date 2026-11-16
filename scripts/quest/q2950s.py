# id 2950 ([Gold Beach] A Golden Opportunity), Gold Richie (1082100)
GOLD_BEACH_DUNES_3 = 120040300

sm.setSpeakerType(4)
sm.setSpeakerID(1082100)
if sm.sendAskYesNo("Good morrow to you, fine experiencer of life's great mysteries! I am Gold Richie, global trader and lottery winner extraordinaire, and I would like to invite you to my newest expedition into recreation, Gold Beach Resort. Come and join us for some fun in the sun, won't you?\r\n\r\n#b(#rGold Beach#b is a special theme dungeon. It has a max level of #rLv. 59#b, with monsters and quest EXP suited to your level."):
    sm.sendNext("Prepare to be transported to pleasurableness!")
    sm.startQuest(parentID)
    sm.completeQuest(parentID)
    sm.warp(GOLD_BEACH_DUNES_3, 0)
sm.dispose()
