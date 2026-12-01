# @frieren: the Frieren collab items for NX. The v271 Cash Shop's catalog is the client's own Commodity.img, so
# the server can't add them there.
# modernms local addition. Paid with the account's NX: NX Prepaid first (what monsters give), then NX Credit.
# Prices are estimates in line with similar Cash Shop items; edit STOCK to change them.

# (item id, NX price)
STOCK = [
    # outfits
    (5681543, 8900),   # Frieren Outfit Set Coupon
    (5681544, 8900),   # Frieren Outfit Set (Ringlets) Coupon
    (5681545, 8900),   # Frieren Outfit Set (Sleep) Coupon
    (5681547, 8900),   # Fern Outfit Set Coupon
    (5681549, 8900),   # Stark Outfit Set Coupon
    (5681546, 8900),   # Himmel Outfit Set Coupon
    (1054555, 4500),   # Frieren's Clothes
    (1054556, 4500),   # Frieren's Winter Clothes
    (1054557, 4500),   # Frieren's Sleep Clothes
    (1054558, 4500),   # Fern's Clothes
    (1054559, 4500),   # Fern's Winter Clothes
    (1054560, 4500),   # Stark's Clothes
    (1054595, 4500),   # Stark's Winter Clothes
    (1054561, 4500),   # Himmel's Clothes
    (1074234, 2500),   # Frieren's Shoes
    (1074235, 2500),   # Fern's Shoes
    (1074236, 2500),   # Stark's Shoes
    (1074263, 2500),   # Stark's Winter Shoes
    (1074237, 2500),   # Himmel's Shoes
    (1082877, 2000),   # Stark's Gloves
    (1082882, 2000),   # Stark's Winter Gloves
    (1103918, 3500),   # Himmel's Blessing (cape)
    (1032360, 2000),   # Frieren's Earrings
    (1012874, 2800),   # Odd Expression (Frieren)
    (1012875, 2800),   # Pouting Expression (Fern)
    # weapons and rings
    (1703722, 4500),   # Frieren's Staff
    (1703723, 4500),   # Fern's Staff
    (1703724, 4500),   # Stark's Axe
    (1703725, 4500),   # Himmel's Sword
    (1115650, 3000),   # Frieren Chat Ring
    (1115753, 3000),   # Frieren Label Ring
    # pets
    (5002828, 6900),   # Lil Frieren
    (5002829, 6900),   # Lil Fern
    (5002830, 6900),   # Lil Stark
    (1803148, 1500),   # Lil Frieren's Staff (pet equip)
    (1803149, 1500),   # Lil Fern's Staff (pet equip)
    (1803150, 1500),   # Lil Stark's Axe (pet equip)
    # hair and face: not sold until the Use-tab style coupons apply on v271; they're free in @style (425xx / 2203x)
    # (2543137, 4500),   # Frieren Hair Coupon
    # (2543138, 4500),   # Frieren Hair (Ringlets) Coupon
    # (2543139, 4500),   # Frieren Hair (Sleep) Coupon
    # (2543140, 4500),   # Fern Hair Coupon
    # (2543141, 4500),   # Stark Hair Coupon
    # (2543142, 4500),   # Himmel Hair Coupon
    # (2897007, 4500),   # Frieren Face Coupon
    # (2897008, 4500),   # Fern Face Coupon
    # (2897009, 4500),   # Stark Face Coupon
    # (2897010, 4500),   # Himmel Face Coupon
    # other
    (2830635, 8900),   # Frierenroid Coupon
    (2830637, 8900),   # Himmelroid Coupon
    (2830606, 3000),   # Frieren: Beyond Journey's End Totem Selector Coupon
    (3019629, 3000),   # Frieren Being Eaten by a Mimic (chair)
    (3019630, 3000),   # Frieren Throwing a Kiss (chair)
    (3019631, 3000),   # Statue of Himmel the Hero (chair)
    (2830641, 2000),   # Frieren: Beyond Journey's End Title Coupon
    (2830504, 2000),   # Maple x Frieren Medal Coupon
    # (2830505, 2000),   # Frieren: Beyond Journey's End Background Coupon: no handler on this server ("can't be used right now")
]

account = chr.getAccount()


def total_nx():
    return account.getNxPrepaid() + account.getNxCredit()


def pay(amount):
    prepaid = min(amount, account.getNxPrepaid())
    if prepaid > 0:
        account.deductNXPrepaid(prepaid)
    if amount - prepaid > 0:
        account.deductNXCredit(amount - prepaid)


sm.setSpeakerID(9010000)  # Maple Administrator
have = total_nx()
menu = "#e#bFrieren: Beyond Journey's End#k#n\r\nYou have #b%s NX#k.\r\n" % "{:,}".format(have)
for i in range(len(STOCK)):
    itemId, price = STOCK[i]
    colour = "#b" if have >= price else "#d"
    menu += "\r\n#L%d#%s#v%d# #t%d##k - %s NX#l" % (i, colour, itemId, itemId, "{:,}".format(price))

sel = sm.sendNext(menu)
if 0 <= sel < len(STOCK):
    itemId, price = STOCK[sel]
    if total_nx() < price:
        sm.sendSayOkay("#t%d# costs #b%s NX#k, and you have #b%s NX#k." % (itemId, "{:,}".format(price), "{:,}".format(total_nx())))
    elif not sm.canHold(itemId):
        sm.sendSayOkay("Please make room in your inventory first.")
    elif sm.sendAskYesNo("Buy #b#t%d##k for #b%s NX#k?" % (itemId, "{:,}".format(price))):
        if total_nx() >= price:  # checked again: NX could have changed while the window was open
            pay(price)
            sm.giveItem(itemId)
        else:
            sm.sendSayOkay("You don't have enough NX anymore.")
