# Hidden Street : Strange Path (993217310)
BOX_FLIP = 57
BOX_FLIP_45 = 45
STARLING = 1541300
STARLING_NPC = 1541304
STRANGER_AT_THE_GATE = 36652
CULVERT_ENTRANCE = 993217315

if sm.hasQuestCompleted(STRANGER_AT_THE_GATE):
    sm.dispose()
sm.lockInGameUI(True, False)
sm.blind(True, 255, 0, 0, 0, 0)
starling = sm.sendNpcController(STARLING_NPC, -500, 160, False)
sm.showNpcSpecialActionByObjectId(starling, "summon", 0)
sm.zoomCamera(0, 1000, 0, -307, 115)
sm.sendDelay(1200)
sm.forcedMove(False, 330)
sm.blind(False, 0, 0, 0, 0, 1000)
sm.sendDelay(2200)
sm.setSpeakerType(3)
sm.setParam(BOX_FLIP)
sm.setColor(1)
sm.sendNext("Oh, the scenery changed. It feels kind of different...")
sm.forcedFlip(True)
sm.setParam(BOX_FLIP_45)
sm.setInnerOverrideSpeakerTemplateID(STARLING)
sm.sendSay("#face0#I didn't know there was a place like this at the excavation site. Hmm... Does it give you any ideas?")
sm.setParam(BOX_FLIP)
sm.sendSay("Hmm...")
sm.forcedFlip(False)
sm.zoomCamera(2500, 1000, 2500, 27, 115)
sm.sendDelay(2000)
sm.sendNpcController(starling, False)
sm.warp(CULVERT_ENTRANCE)
sm.dispose()
