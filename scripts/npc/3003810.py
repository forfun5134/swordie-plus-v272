# Velivah (3003810). At the Labyrinth of Suffering Deep Core Base (450011320) she sends you into the Labyrinth Dungeon
# for [Daily Quest] Clear the Labyrinth Dungeon (35583) and the Alliance Expedition missions (35271, 35274, 35283).
# A random Labyrinth room (450011100-450011119) of your own; field/enter_BM2_Field places what the quests need.
import random
QUESTS = (35583, 35271, 35274, 35283)
sm.setSpeakerID(3003810)
if sm.getFieldID() == 450011320 and any(sm.hasQuest(q) and not sm.isComplete(q) for q in QUESTS):
    if sm.sendAskYesNo("The guardians of time are responsible for this place.\r\n\r\n#b(Enter the Labyrinth Dungeon?)#k"):
        sm.warpInstanceIn(450011100 + random.randint(0, 19), 0)
else:
    sm.sendSayOkay("The guardians of time are responsible for this place.")
sm.dispose()
