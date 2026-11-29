# Operation Ultima Training Report: a Train press asks for confirmation with GMS's own text,
# then levels the skill, which writes 506005 and shows the "<name> is now Lv. N." toast.
from net.swordie.ms.client.character.ultima import UltimaTraining

sm.setSpeakerType(3)
sm.setParam(4)
sm.setInnerOverrideSpeakerTemplateID(9010000)

try:
    row = int(slot)
except NameError:
    row = -1  # run without a Training Report row (talking to the NPC itself): nothing to train
prompt = UltimaTraining.trainingPrompt(chr, row) if row >= 0 else None
if prompt is None:
    sm.sendSayOkay("You cannot train that skill right now.")
else:
    if sm.sendAskYesNo(prompt):
        UltimaTraining.trainFromDialog(chr, row)
