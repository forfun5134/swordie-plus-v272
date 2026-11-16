# Frozen Secondary Weapon Box: the class's Frozen secondary weapon (SetBoxes, Frozen Set 510)
from net.swordie.ms.client.character.items import SetBoxes

why = SetBoxes.openFromScript(chr, parentID)
if why is not None:
    sm.chat(why)
