# Operation Ultima Training Report: a Train press asks for confirmation with GMS's own text (2026-11-26 reference),
# then levels the skill, which writes 506005 and shows the "<name> is now Lv. N." toast.
from net.swordie.ms.client.character.ultima import UltimaTraining

sm.setSpeakerType(3)
sm.setParam(4)
sm.setInnerOverrideSpeakerTemplateID(9010000)

prompt = UltimaTraining.trainingPrompt(chr, int(slot))
if prompt is None:
    sm.sendSayOkay("You cannot train that skill right now.")
else:
    if sm.sendAskYesNo(prompt):
        UltimaTraining.trainFromDialog(chr, int(slot))
