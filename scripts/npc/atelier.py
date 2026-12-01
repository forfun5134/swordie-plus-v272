# @atelier: Halloween Ethereal Atelier exchange for Pumpkin Candles. modernms local addition.
# Prices from Nexon's "Halloween Ethereal Atelier: Pumpkin Candles" post. (Double-clicking a candle can't open this:
# the client sends nothing for an item without a use.) Angel Feathers, which the Atelier Reliquary used to give,
# are turned into candles 1:1 first.

CANDLE = 2832993
FEATHER = 2830852

# (item id, price, note shown after the name)
STOCK = [
    (2832996, 180, ""),   # Love on Tap Set Coupon
    (2832997, 180, ""),   # Love Heals All Set Coupon
    (2830707, 150, ""),   # Amethyst Gothic Set Selector Coupon
    (2830708, 150, ""),   # Pumpkin Witch Set Selector Coupon
    (2833000, 130, ""),   # Dapper Abyss Set Coupon
    (2833039, 130, ""),   # Ghost Mummy Bear Set
    (2833040, 130, ""),   # Hallow Skeleton Set
    (5153028, 130, " (may not work yet)"),  # Custom Skin Coupon
    (2832998, 100, ""),   # Ribbon Little Ghost Set Coupon
    (2832999, 100, ""),   # Simple Little Ghost Set Coupon
    (5783000, 90, " (may not work yet)"),   # Skin Prism
    # (2637596, 90, ""),    # Soft/Blushing Lavender Skin Coupon -- beauty coupons don't apply on v271 yet
    (2832994, 80, ""),    # Halloween Atelier Premium Title Coupon
    (2833001, 60, ""),    # Mischievous Kitty Pumpkin Set Coupon
    (2833002, 60, ""),    # Mischievous Kitty Ribbon Set Coupon
    (5782003, 50, ""),    # Coloring Prism Pro
    (5503000, 50, " (may not work yet)"),   # Freestyle Coupon
    (2832995, 45, ""),    # Halloween Atelier Title Selector Coupon
    # (2833003, 45, ""),    # Ethereal Atelier Hair (M) Selector Coupon -- beauty coupons don't apply on v271 yet
    # (2833004, 45, ""),    # Ethereal Atelier Hair (F) Selector Coupon -- beauty coupons don't apply on v271 yet
    (2832775, 40, ""),    # Toothy Smirk Face Accessory Selector Coupon
    (5782004, 25, " (may not work yet)"),   # Weapon Effect Prism
    (2833042, 20, ""),    # Skeleton Mask Selector Coupon
    (2833041, 20, ""),    # Arcane River Pop-Up Book Chair Selector Coupon
    (2639004, 20, ""),    # Clear Chair/Mount Selector Coupon
    (2833005, 15, ""),    # Halloween Face Accessory Selector Coupon
    (2833023, 10, ""),    # One-Eyed Grim Reaper Set Coupon
    (2833025, 10, ""),    # Meow Candy Set Coupon
    (2833026, 10, ""),    # Vampire Phantom Set Coupon
    (2833024, 10, ""),    # Ghost Bride Set Coupon
    (2830576, 5, ""),     # Mystery Expression Face Accessory Box
]

sm.setSpeakerID(9010000)  # Maple Administrator

feathers = sm.getQuantityOfItem(FEATHER)
if feathers > 0 and sm.canHold(CANDLE, feathers):
    sm.consumeItem(FEATHER, feathers)
    sm.giveItem(CANDLE, feathers)
    sm.sendNext("Your #b%d #t%d##k became #b%d #t%d##k." % (feathers, FEATHER, feathers, CANDLE))

have = sm.getQuantityOfItem(CANDLE)
menu = "#e#bHalloween Ethereal Atelier#k#n\r\nYou have #b%d#k #t%d#.\r\n" % (have, CANDLE)
for i in range(len(STOCK)):
    itemId, price, note = STOCK[i]
    colour = "#b" if have >= price else "#d"
    menu += "\r\n#L%d#%s#v%d# #t%d##k - %d candles%s#l" % (i, colour, itemId, itemId, price, note)

sel = sm.sendNext(menu)
if 0 <= sel < len(STOCK):
    itemId, price, note = STOCK[sel]
    have = sm.getQuantityOfItem(CANDLE)
    most = have // price
    if most < 1:
        sm.sendSayOkay("#t%d# costs #b%d#k #t%d#, and you have #b%d#k." % (itemId, price, CANDLE, have))
    else:
        count = 1
        if most > 1:
            count = sm.sendAskNumber("How many #t%d#? (%d candles each, you can afford %d)" % (itemId, price, most),
                                     1, 1, most)
        if not sm.canHold(itemId, count):
            sm.sendSayOkay("Please make room in your inventory first.")
        elif sm.sendAskYesNo("Exchange #b%d #t%d##k for #b%d x #t%d##k?" % (price * count, CANDLE, count, itemId)):
            if sm.hasItem(CANDLE, price * count):  # checked again: the count could have changed while the window was open
                sm.consumeItem(CANDLE, price * count)
                sm.giveItem(itemId, count)
            else:
                sm.sendSayOkay("You don't have enough #t%d# anymore." % CANDLE)
