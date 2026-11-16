# Secret Swamp (Part of Root Abyss Quest Line)
execfile("scripts/quest/_dialogue.py")
COLOSSAL_ROOT = 910700200

if sm.hasQuest(30000):
    sm.lockInGameUI(True)
    sm.sendDelay(3000)
    sm.setPlayerAsSpeaker()
    sm.sendNext("This fog is too thick! I gotta keep my senses sharp. Who knows what's lurking out there...")

    sm.lockInGameUI(False)
elif sm.hasQuest(30003):
    sm.lockInGameUI(True)
    sm.sendDelay(2000)
    setSpeaker(SPEAKER_BOX, 0, BOX_FLIP, 1)
    sm.sendSay("What the... the exit seems fine! What was that girl talking about?")
    sm.sendDelay(500)
    sm.lockInGameUI(False)
    sm.warp(COLOSSAL_ROOT)
    sm.dispose()

else:
    sm.dispose()
