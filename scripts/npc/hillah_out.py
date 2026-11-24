# Leave Hilla's Tower: Medina (2184001), the exit statue (9091003) and the exit portal (pt_hillah), Normal and Hard.
# GMS v272: out to Hilla's Tower Entrance, the tower's forced return, whose exit portal leads on (2234 Channel 1
# 23:54:11.926 with Hilla alive, 2356 Channel 1 24:29:51.752 after her defeat)
from net.swordie.ms.constants import BossConstants

HILLA_TOWER_ENTRANCE = 262030000
MEDINA = 2184001
BOX_OVERRIDE = 4

fieldId = sm.getFieldID()
hillaAlive = sm.hasMobsInField(fieldId, BossConstants.HILLA_NORMAL) or sm.hasMobsInField(fieldId, BossConstants.HILLA_HARD)
sm.setSpeakerType(3)
sm.setSpeakerID(0)
sm.setParam(BOX_OVERRIDE)
sm.setColor(0)
sm.setInnerOverrideSpeakerTemplateID(MEDINA)
if sm.sendAskYesNo("Would you like to finish the challenge and leave?") and (
        not hillaAlive or sm.sendAskYesNo("Are you really going to leave us to suffer under Hilla's torment?!")):
    sm.warpInstanceOut(HILLA_TOWER_ENTRANCE, 0)
sm.dispose()
