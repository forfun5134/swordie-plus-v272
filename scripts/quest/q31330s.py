CHIEF_TATAMO = 2081000
LEAFRE = 240000000

sm.setSpeakerType(4)
sm.setSpeakerID(CHIEF_TATAMO)
if sm.sendAskYesNo("Please, if you have the time, would you lend me your ear? I'm in desperate need of an experienced warrior. If you can, come with me to Leafre village, the home of we Halflingers?\r\n\r\n#b#e(If you accept, you'll automatically travel to Leafre.)#n#k"):
    sm.startQuestNoCheck(parentID)
    sm.warp(LEAFRE)
sm.dispose()
