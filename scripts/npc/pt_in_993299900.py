# Operation Ultima (Event List tab 4, row 99, Move to the forward operating base): GMS asks first, as Neinheart
# ("Do you want to go to the forward operating base now?"), then warps.
from net.swordie.ms.client.character.ultima import UltimaEvent

sm.setSpeakerType(3)
sm.setInnerOverrideSpeakerTemplateID(9063990)
if sm.sendAskYesNo("Do you want to go to the forward operating base now?"):
    UltimaEvent.warpToFob(chr)
