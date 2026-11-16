# Moco in the Erda Torrent: the way back to where the questline was entered
execfile("scripts/quest/_dialogue.py")
from net.swordie.ms.client.character.hexa import SixthJobQuest as SJ

MOCO = 3004300
MOCO_TORRENT = 3006387
BOX_MOCO = 5

setSpeaker(SPEAKER_NPC, MOCO_TORRENT, BOX_MOCO, 0)
sm.setInnerOverrideSpeakerTemplateID(MOCO)
if sm.sendNext("Return to your previous location?\r\n\r\n#b#L0# Return to previous location.#l\r\n#L1# Not right now.#l") == 0:
    sm.sendSay("You can resume your adventure from this point by #bcontinuing the 6th Job Advancement quest#k.")
    SJ.leave(chr)
sm.dispose()
