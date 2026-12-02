# Furnishing Samples (Item.wz spec: script consume_<id>, npc 9400920), sold by Miranda for Home Coin: "#cDouble-click#
# to instantly obtain one of the possible furnishings from the #c<pack>## without a shopping trip" (item description,
# GMS). One furnishing of the pack (HomeShopping, the packs of GMS's SetShoppingInfo) at random, into the Use inventory
# like the Housewarming Gift's; the odds and any line from Amy aren't known.
import random
from net.swordie.ms.client.character.home import HomeShopping

pack = HomeShopping.pack(PACK)
if pack is None:
    sm.chat("This furnishing sample's pack (%s) isn't known." % PACK)
elif sm.getEmptyInventorySlots(2) < 1:
    sm.chat("You need a free slot in your Use inventory.")
else:
    sm.consumeItem(SAMPLE)
    sm.giveItem(random.choice(list(pack.items())), 1)
sm.dispose()
