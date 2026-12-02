# Sia Astelle Outfit Selector Coupon: Dream of Stars or Dream of Hope Outfit Set.
from net.swordie.ms.client.character.items import GiftBoxes

DREAM_OF_STARS = [1006847, 1051902, 1074188]
DREAM_OF_HOPE = [1006846, 1051901, 1074187]
CHOICES = {
    0: ("Dream of Stars Outfit Set", DREAM_OF_STARS),
    1: ("Dream of Hope Outfit Set", DREAM_OF_HOPE),
}

sm.setSpeakerID(9010000)
choice = sm.sendNext("Choose an outfit set from #t%d#:\r\n"
                     "#L0#Dream of Stars Outfit Set#l\r\n"
                     "#L1#Dream of Hope Outfit Set#l" % parentID)
if choice in CHOICES:
    _, items = CHOICES[choice]
    if not GiftBoxes.openApart(chr, parentID, items, 0):
        sm.sendSayOkay("Please make 3 slots of room in your Decorative inventory first.")
