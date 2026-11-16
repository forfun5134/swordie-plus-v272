# Edelstein at Night (993201400): Wonny at the wall, ending [Verne Mine] The Truth (23190)
execfile("scripts/quest/_dialogue.py")

WONNY = 2159589
EDELSTEIN = 310000000
THE_TRUTH = 23190

if sm.hasQuest(THE_TRUTH):
    sm.removeAdditionalEffect()
    sm.lockInGameUI(True, False)
    sm.blind(True, 255, 0, 0, 0, 0)
    sm.zoomCamera(0, 1500, 0, 1766, -66)
    sm.sendDelay(200)
    sm.sendDelay(500)
    sm.forcedMove(True, 100)
    sm.blind(False, 0, 0, 0, 0, 1000)
    sm.sendDelay(2000)
    boxSpeaker(WONNY, BOX_CLOSEABLE, 1)
    sm.sendNext("#face0#...")
    sm.sendSay("#face0#What are you looking at? I'm not standing here because I miss Gabrielle. I just...want to make sure that no thieves get in. Yeah. ")
    sm.sendSay("#face0#Unless you have something to say, get out of here. I don't have time for you.")
    sm.blind(True, 255, 0, 0, 0, 500)
    sm.sendDelay(500)
    sm.lockInGameUI(False, True)
    sm.completeQuestNoCheck(THE_TRUTH)
    sm.warp(EDELSTEIN, 0)
else:
    sm.warp(EDELSTEIN, 0)
sm.dispose()
