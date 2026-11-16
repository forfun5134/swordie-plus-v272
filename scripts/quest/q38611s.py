# [6th Job] Continue with the Job Advancement: back into the Erda Torrent where it was left
execfile("scripts/quest/_dialogue.py")
from net.swordie.ms.client.character.hexa import SixthJobQuest as SJ

MOCO = 3004300

setSpeaker(SPEAKER_BOX, 0, NPC_BOX, 0)
sm.setInnerOverrideSpeakerTemplateID(MOCO)
if sm.sendAskYesNo("Do you want to continue the [6th Job Advancement] quest?\r\n#rNote: you will return to the location Moco logged.#k"):
    SJ.enter(chr)
sm.dispose()
