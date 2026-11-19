# Leave the Baldrix fight.
from net.swordie.ms.constants import BossConstants
from net.swordie.ms.enums import BossCooldown

CHESTS = BossCooldown.Baldrix.getTemplateIds()

mobs = [m.getTemplateId() for m in sm.getField().getMobs()]
others = [c for c in sm.getField().getChars() if c.getId() != chr.getId()]
if not mobs:
    question = "Would you like to leave?"
elif all(t in CHESTS for t in mobs):
    question = "Would you like to leave? The unopened treasure will be lost."
elif others:
    question = "Would you like to leave the fight? Your party will continue without you."
else:
    # GMS v272 End Bosses 18:52:04.958 (solo, fight on): speaker type 3, no NPC, param 0x38, color 1
    question = "Do you want to exit?"
sm.setSpeakerID(0)
sm.flipSpeaker()
sm.flipDialoguePlayerAsSpeaker()
sm.setBoxChat()
sm.setColor(1)
sm.setSpeakerType(3)
if sm.sendAskYesNo(question):
    # GMS 18:52:05.277: back at the lobby's spawn point
    sm.warpInstanceOut(BossConstants.BALDRIX_LOBBY, 0)
sm.dispose()
