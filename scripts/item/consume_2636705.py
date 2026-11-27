# Complete Sylph Ring Coupon (2636705): the description says "pick 1 of the 6 Complete Sylph Rings and 10 of the
# Sylph Stone types". The six rings and six stones are the client's own pairs, in its order: Strength, Dexterity,
# Intelligence, Luck, Health, Balance. The chosen ring is given with 10 stones of the matching type.
RINGS = [
    (1114226, 2643002, "Strength"),
    (1114227, 2643003, "Dexterity"),
    (1114228, 2643004, "Intelligence"),
    (1114229, 2643005, "Luck"),
    (1114230, 2643006, "Health"),
    (1114231, 2643007, "Balance"),
]

sm.setSpeakerID(9010000)
text = "Pick 1 of the 6 Complete Sylph Rings:\r\n"
for i in range(len(RINGS)):
    ring, stone, label = RINGS[i]
    text += "#L%d##i%d# #t%d# (%s) + 10 #t%d##l\r\n" % (i, ring, ring, label, stone)
selection = sm.sendNext(text)
if 0 <= selection < len(RINGS):
    ring, stone, label = RINGS[selection]
    sm.giveItem(ring)
    sm.giveItem(stone, 10)
    sm.consumeItem()
else:
    sm.sendSayOkay("Nothing was selected.")
