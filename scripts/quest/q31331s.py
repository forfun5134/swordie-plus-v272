CHIEF_TATAMO = 2081000
NEAR_THE_FOREST_CROSSROAD = 924030006

sm.setSpeakerType(4)
sm.setSpeakerID(CHIEF_TATAMO)
sm.sendNext("I know it sounds preposterous... but what if I told you that the mountain looming over the forest is actually the body of a gigantic creature? If the rumors are true, then what would a tiny folk like us look like to that kind of #rStone Colossus#k? We'd be smaller than the dust on a ladybug's foot! It might even trod on Leafre by mistake!")
if sm.sendAskYesNo("The explorers are searching the mountain for evidence of the Stone Colossus... but I can't help but worry. That's why I sought out an experienced warrior like you... I think you're the only one who can get to the bottom of this mystery."):
    sm.startQuestNoCheck(parentID)
    sm.setParam(1)
    sm.sendNext("Thank you! Please find out if that mountain really is a massive creature and, if so, #bhow it feels about the Halflingers and other residents of Minar Forest#k. ")
    sm.sendSay("Ah, yes. Reaching the explorers in South Minar Forest will be a bit tricky. But I can show you a path that will take you close to their base. Good luck!\r\n\r\n#b#e(You will be automatically moved to near the Explorer Base.)#n#k")
    sm.warp(NEAR_THE_FOREST_CROSSROAD)
sm.dispose()
