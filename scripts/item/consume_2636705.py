# Complete Sylph Ring Coupon (2636705): pick 1 of the 6 Complete Sylph Rings, then 1 of the Sylph Stones/Crystals
# for the Complete Sylph Ring, and get 10 of it. The ring's onlyUpgrade list is 2643116-2643127; the 2643002-2643007
# stones only fit the Awakened Sylph Pendant. The ring has 10 upgrade slots and each stone fills one.
from net.swordie.ms.enums import InvType

RINGS = [
    (1114226, "Strength"),
    (1114227, "Dexterity"),
    (1114228, "Intelligence"),
    (1114229, "Luck"),
    (1114230, "Health"),
    (1114231, "Balance"),
]
STONES = [
    (2643116, "Strong Sylph Stone", "STR, Weapon ATT, DEF"),
    (2643117, "Dexterous Sylph Stone", "DEX, Weapon ATT, DEF"),
    (2643118, "Intelligent Sylph Stone", "INT, Weapon ATT, DEF"),
    (2643119, "Lucky Sylph Stone", "LUK, Weapon ATT, DEF"),
    (2643120, "Healthy Sylph Stone", "HP, Weapon ATT, DEF"),
    (2643121, "Balanced Sylph Stone", "All Stats, Weapon ATT, DEF"),
    (2643122, "Strong Sylph Crystal", "STR, Magic ATT"),
    (2643123, "Dexterous Sylph Crystal", "DEX, Magic ATT"),
    (2643124, "Intelligent Sylph Crystal", "INT, Magic ATT"),
    (2643125, "Lucky Sylph Crystal", "LUK, Magic ATT"),
    (2643126, "Healthy Sylph Crystal", "HP, Magic ATT"),
    (2643127, "Balanced Sylph Crystal", "All Stats, Magic ATT"),
]
STONE_COUNT = 10

sm.setSpeakerID(9010000)
if sm.getEmptyInventorySlots(InvType.CONSUME) < 2:
    sm.sendSayOkay("Please make room in your Use inventory first.")
else:
    text = "Pick 1 of the 6 Complete Sylph Rings:\r\n"
    for i in range(len(RINGS)):
        ring, label = RINGS[i]
        text += "#L%d##i%d# #t%d# (%s)#l\r\n" % (i, ring, ring, label)
    ringChoice = sm.sendNext(text)
    if not (0 <= ringChoice < len(RINGS)):
        sm.sendSayOkay("Nothing was selected.")
    else:
        ring, label = RINGS[ringChoice]
        text = "Pick the Sylph Stone for your #t%d#.\r\nYou will get #b%d#k of it.\r\n" % (ring, STONE_COUNT)
        for i in range(len(STONES)):
            stone, name, effect = STONES[i]
            text += "#L%d##i%d# #t%d# (%s)#l\r\n" % (i, stone, stone, effect)
        stoneChoice = sm.sendNext(text)
        if 0 <= stoneChoice < len(STONES):
            stone = STONES[stoneChoice][0]
            sm.giveEquipAtLevel(ring, 6) # the Complete ring is the final growth stage (info/level/info/1..6)
            sm.giveItem(stone, STONE_COUNT)
            sm.consumeItem()
        else:
            sm.sendSayOkay("Nothing was selected.")
