# 58756 [Mushroom Shrine Tales] A Tale of Nine Tails - start
KINO_KONOKO = 9110002
NEGLECTED_CEMETARY = 800023000

sm.setSpeakerType(4)
sm.setSpeakerID(KINO_KONOKO)
if not sm.sendAskYesNo("(Will you go look for the Earth Element?)"):
    sm.dispose()
sm.warp(NEGLECTED_CEMETARY)
sm.dispose()
