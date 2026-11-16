# Vanishing Journey : Somewhere in the Nameless Town (993063090)
ARRIVAL_RECORD = 34124
MOLTO = 3003102
POCO = 3003103
BOX = 37
LEGATO = 3003111
BOX_FLIP = 57
DEEP_IN_THE_VANISHING_JOURNEY = 993063091
NAMELESS_TOWN = 450001000


def skipped():
    if sm.isSceneSkipping():
        sm.sendNpcController(molto, False)
        sm.sendNpcController(poco, False)
        sm.setQuestEx(ARRIVAL_RECORD, "000", "2")
        sm.lockInGameUI(False, True)
        sm.warp(NAMELESS_TOWN)
        sm.dispose()


molto = 0
poco = 0
if sm.getQuestEx(ARRIVAL_RECORD, "000") == "2":
    sm.warp(NAMELESS_TOWN)
    sm.dispose()
sm.lockInGameUI(True, False)
sm.blind(True, 255, 0, 0, 0, 0)
sm.sendDelay(500)
skipped()
sm.zoomCamera(0, 1000, 0, -1634, -440)
sm.blind(False, 0, 0, 0, 0, 1500)
sm.sendDelay(1500)
skipped()
sm.zoomCamera(3000, 1000, 3000, -1334, -48)
sm.forcedMove(False, 1024)
sm.sendDelay(100)
skipped()
sm.forcedFlip(True)
sm.sendDelay(1500)
skipped()
sm.zoomCamera(3000, 1000, 3000, -1034, -48)
sm.forcedFlip(False)
sm.forcedMove(False, 325)
sm.sendDelay(100)
skipped()
sm.forcedFlip(True)
sm.sendDelay(1200)
skipped()
sm.zoomCamera(5000, 1000, 5000, -34, -48)
sm.forcedFlip(False)
sm.forcedMove(False, 635)
molto = sm.sendNpcController(MOLTO, 801, -255)
poco = sm.sendNpcController(POCO, 870, -243)
sm.setSpeakerType(3)
sm.setParam(BOX)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(LEGATO)
sm.sendNext("You're... The one from that one time... Hmm. No, you look alike, but something is different...")
skipped()
sm.forcedFlip(True)
sm.sendDelay(100)
skipped()
sm.setParam(BOX_FLIP)
sm.sendNext("#fc0xFFbfbfbf#(A lookalike...? #bKao#fc0xFFbfbfbf#, maybe?)")
skipped()
sm.sendSay("#fc0xFFbfbfbf#(Maybe you should ask Kao about it?)")
skipped()
sm.sendDelay(1000)
skipped()
sm.blind(True, 255, 0, 0, 0, 500, 2)
sm.sendDelay(500)
skipped()
sm.sendNpcController(molto, False)
sm.sendNpcController(poco, False)
sm.lockInGameUI(False, True)
sm.warp(DEEP_IN_THE_VANISHING_JOURNEY)
sm.dispose()
