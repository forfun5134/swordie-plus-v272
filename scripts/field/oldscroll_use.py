# Root Abyss quest Sleepywood: the old scroll works, back to the Colossal Root (Root Ruckus 2)
execfile("scripts/quest/_dialogue.py")
COLOSSAL_ROOT = 910700200

if sm.hasQuest(30004):
    sm.lockInGameUI(True)
    sm.sendDelay(2000)
    setSpeaker(SPEAKER_BOX, 0, BOX_FLIP, 1)
    sm.sendSay("Welp, this thing is ancient, but seems to be working. Guess I should head back.")
    sm.sendDelay(500)
    sm.lockInGameUI(False)
    sm.warp(COLOSSAL_ROOT)
sm.dispose()
