# Raccoon Hill Situation (9112005): the ruined path to Raccoon Hill that Into the Wilds asks you to look over
from net.swordie.ms.connection.packet import UserPacket
INTO_THE_WILDS = 58723
ON_THE_WAY_TO_RACCOON_HILL = 800020001
RACCOON_HILL = 800020002
PARAM_2 = 2

if sm.getFieldID() == ON_THE_WAY_TO_RACCOON_HILL:
    key = "pt1"
    line = "#b(The forest is ruined... it's as thought there was a fierce battle here.)#k"
elif sm.getFieldID() == RACCOON_HILL:
    key = "pt2"
    line = "#b(It's a Raccoon Yokai. But it seems to have collapsed. Did someone attack the Raccoon Yokai?)#k"
else:
    sm.dispose()
sm.setQuestEx(INTO_THE_WILDS, key, "clear")
sm.setSpeakerType(4)
sm.setSpeakerID(9112005)
sm.setParam(PARAM_2)
sm.showQuestCompleteEffect()
sm.sendNext(line)
chr.write(UserPacket.scriptProgressMessage("Use the portal to proceed to the next map."))
sm.dispose()
