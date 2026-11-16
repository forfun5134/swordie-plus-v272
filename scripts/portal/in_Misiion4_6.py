# Deep Within Sol Erda, gate 6: into the Sol Erda flood once the stone of [6th Job] Collect the ... Symbol is full
from net.swordie.ms.client.character.hexa import SixthJobQuest as SJ

GATE = 6
GATE_6_MISSION = 993217790

blocked = SJ.regainBlocked(chr, GATE)
if blocked is not None:
    sm.chatScript(blocked)
else:
    sm.setSpeakerType(3)
    sm.setParam(2)
    sm.setColor(0)
    if sm.sendAskAccept2("Should I enter the Sol Erda flood?"):
        sm.warp(GATE_6_MISSION, 0)
sm.dispose()
