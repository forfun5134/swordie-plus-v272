# 38846 [Heliseum] Eastern Castle Situation - start (Edea)
execfile("scripts/quest/_heliseum_nova.py")
SITTING_ROOM_ENTRY = 401053002
LABORATORY_B2 = 401052100
ELSEWHERE_SAY = 2

if sm.getFieldID() != SITTING_ROOM_ENTRY:
    sm.setSpeakerType(4)
    sm.setSpeakerID(EDEA)
    sm.setParam(ELSEWHERE_SAY)
    sm.sendSayOkay("I don't think I can do that here. Let's go somewhere else and try again.")
    sm.warp(SITTING_ROOM_ENTRY)
    sm.dispose()
edea("We're going to steal the key from the guardian of the east first. Please head towards the #bEast Laboratory#k of the #bTyrant's Castle#k. We don't know what enemies are there, as that area hasn't been scouted yet, but there will surely be unidentified creatures if the guardian still remains.")
if askEdea("Go to #bLaboratory B2#k and defeat the #renemies#k to ascertain the situation. Defeat around #r30#k and then contact me over the communicator.\n\n#e#r* You will move to the quest map automatically upon accepting.#k"):
    edea("Then I'll leave it to you.")
    sm.startQuest(parentID)
    sm.warp(LABORATORY_B2)
sm.dispose()
