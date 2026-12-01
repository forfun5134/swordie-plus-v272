# Challenger Pass (Event List category 1, event 1): start sets the pass records and opens window 1800.
from net.swordie.ms.client.character.challenger import ChallengerPass

MAPLE_ADMINISTRATOR = 9010000
PARAM = 4

reason = ChallengerPass.refusalReason(chr)
if reason is not None:
    sm.setSpeakerType(3)
    sm.setParam(PARAM)
    sm.setInnerOverrideSpeakerTemplateID(MAPLE_ADMINISTRATOR)
    sm.sendSayOkay("You cannot participate in Challenger Pass.\r\n\r\n" + reason)
else:
    ChallengerPass.start(chr)
