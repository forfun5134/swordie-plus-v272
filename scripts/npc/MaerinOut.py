# Leave the Mayrin fight.
from net.swordie.ms.enums import BossCooldown

CHESTS = BossCooldown.Mayrin.getTemplateIds()

mobs = [m.getTemplateId() for m in sm.getField().getMobs()]
if not mobs:
    question = "Would you like to leave?"
elif all(t in CHESTS for t in mobs):
    question = "Would you like to leave? The unopened treasure will be lost."
else:
    question = "Would you like to leave the fight? The fight will be lost."
if sm.sendAskYesNo(question):
    sm.warpInstanceOut(993297000, 2)
sm.dispose()
