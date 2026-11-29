# The service commits the box and claim before this receipt is shown.
from net.swordie.ms.client.character import HeroicGiftClaims

if not chr.getWorld().isReboot():
    execfile("scripts/quest/undefined.py")
else:
    sm.setSpeakerType(4)
    sm.setSpeakerID(9010000)
    sm.sendSayOkay(HeroicGiftClaims.acquireMessage(chr, sm.acquireHeroicGift()))
