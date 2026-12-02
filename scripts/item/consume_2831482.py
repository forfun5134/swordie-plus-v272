# Express Booster: summons Searing Flame Monsters for 100 seconds.
from net.swordie.ms.client.character.items import VipBooster

why = VipBooster.useExpress(chr)
if why is None:
    sm.consumeItem()
else:
    sm.sendSayOkay(why)
