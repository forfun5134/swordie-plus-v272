# VIP Booster: summons Flame Monsters for 100 seconds.
from net.swordie.ms.client.character.items import VipBooster

why = VipBooster.use(chr)
if why is None:
    sm.consumeItem()
else:
    sm.sendSayOkay(why)
