# Complete Sylph Ring Coupon (2636705): the description says "pick 1 of the 6 Complete Sylph Rings and 10 of the
# Sylph Stone types". The six rings are the client's own order: Strength, Dexterity, Intelligence, Luck, Health,
# Balance. The ring's onlyUpgrade list is 2643116-2643127, the Sylph Stones/Crystals for the Complete Sylph Ring
# (the 2643002-2643007 stones only work on the Awakened Sylph Pendant, so they can't enhance this ring).
# The ring has 10 upgrade slots, so the coupon gives 10 of every stone type; nothing in the coupon asks for one type.
from net.swordie.ms.enums import InvType

RINGS = [
    (1114226, "Strength"),
    (1114227, "Dexterity"),
    (1114228, "Intelligence"),
    (1114229, "Luck"),
    (1114230, "Health"),
    (1114231, "Balance"),
]
STONES = list(range(2643116, 2643128)) # Strong/Dexterous/Intelligent/Lucky/Healthy/Balanced Stone and Crystal

sm.setSpeakerID(9010000)
if sm.getEmptyInventorySlots(InvType.CONSUME) < len(STONES):
    sm.sendSayOkay("Please make room in your Use inventory first.")
else:
    text = "Pick 1 of the 6 Complete Sylph Rings:\r\n"
    for i in range(len(RINGS)):
        ring, label = RINGS[i]
        text += "#L%d##i%d# #t%d# (%s)#l\r\n" % (i, ring, ring, label)
    selection = sm.sendNext(text)
    if 0 <= selection < len(RINGS):
        ring, label = RINGS[selection]
        sm.giveItem(ring)
        for stone in STONES:
            sm.giveItem(stone, 10)
        sm.consumeItem()
    else:
        sm.sendSayOkay("Nothing was selected.")
