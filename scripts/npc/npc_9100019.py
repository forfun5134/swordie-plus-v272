# Ari (9100019), Free Market: the server's NX shop. Enhancing scrolls by tier, cash-shop cubes and assist scrolls
# at their Cash Shop price, utility items (resets, slots, storage, teleport), pet items, EXP coupons, every damage
# skin (searchable, with a preview of its numbers), megaphones and other conveniences, and Platinum Scissors
# of Karma used on an untradable item.
# Bulk discount on every stack: see BULK.
from net.swordie.ms.constants import ItemConstants
from net.swordie.ms.enums import InvType
from net.swordie.ms.loaders import ItemData
from net.swordie.ms.world import HeroicRules, WorldType

# Enhancing items @enhance also offers cost what @enhance charges in mesos at 100 mesos per NX (Epic potential,
# bonus potential, flames, Golden Hammer); the higher tiers are priced by hunting income.
ENHANCING = [
    ("Potential scrolls", [
        [2049401, 5000],        # Potential Scroll (Rare)
        [2049700, 10000],       # Epic Potential Scroll 100%
        [2049790, 1000000],     # Unique Potential Scroll 100%
        [2049785, 10000000],    # Legendary Potential Scroll 50%
    ]),
    ("Bonus potential scrolls", [
        [2048305, 150000],      # Bonus Potential Scroll 70% (Rare)
        [2048306, 200000],      # Special Bonus Potential Scroll (third line guaranteed)
        [2049731, 1500000],     # Bonus Epic Potential Scroll 100%
    ]),
    ("Chaos scrolls", [
        [2049100, 10000],       # Chaos Scroll 60%
        [2049116, 40000],       # Miraculous Chaos Scroll 60%
        [2049129, 200000],      # Chaos Scroll of Goodness 50%
        [2049181, 2000000],     # Incredible Chaos Scroll of Goodness 100%
    ]),
    ("Clean Slate & Innocence", [
        [2049003, 10000],       # Pure Clean Slate Scroll 20%
        [2049047, 200000],      # Pure Clean Slate Scroll 100%
        [2049600, 50000],       # Innocence Scroll 70%
        [2049624, 200000],      # Innocence Scroll 100%
        [2530000, 10000],       # Lucky Day Scroll
    ]),
    ("Star Force", [
        [2049301, 10000],       # Equipment Enhancement Scroll
        [2049300, 250000],      # Advanced Equip. Enhancement Scroll
        [2049370, 20000000],    # Star Force 12-Star Enhancement (sets the item to 12 stars)
        [2049372, 60000000],    # Star Force 15-Star Enhancement
        [2049371, 200000000],   # Star Force 17-Star Enhancement
        [2049376, 1000000000],  # Star Force 20-Star Enhancement
    ]),
    ("Flames & hammers", [
        [2048716, 20000],       # Powerful Rebirth Flame
        [2048717, 60000],       # Eternal Rebirth Flame
        [2048753, 80000],       # Black Rebirth Flame
    ]),
]

# Cash Shop items at their Cash Shop price
CUBES = [
    [5062009, 1200],    # Red Cube
    [5062010, 2200],    # Black Cube
    [5062500, 2400],    # Bonus Potential Cube
    [5062503, 3500],    # Bonus Bright Cube
    [5062800, 1900],    # Miracle Circulator
    [5064000, 5500],    # Shielding Ward
    [5064100, 2800],    # Shield Scroll
    [5064300, 2400],    # Guardian Scroll
    [5064400, 5520],    # Return Scroll
    [5064200, 6000],    # Perfect Innocence Scroll
    [5062400, 2700],    # Fusion Anvil
]

UTILITY = [
    [5040004, 1500],    # Hyper Teleport Rock
    [5050100, 4000],    # AP Reset Scroll
    [5051001, 4000],    # SP Reset Scroll (full)
    [5050004, 2500],    # Job Adv 4 Skill SP Reset Scroll
    [5430000, 6900],    # Extra Character Slot Coupon
    [5742004, 1000],    # Familiar Slot Expansion Coupon
    [5450005, 1000],    # Portable Storage (30-day)
    [5060000, 1800],    # Item Tag
]

PETS = [
    [5068300, 4000],    # Wisp's Wondrous Wonderberry (random pet)
    [5460000, 2500],    # Pet Snack
    [5249000, 1000],    # Premium Pet Food
    [5170000, 2100],    # Pet Name Tag
]

BOOSTS = [
    [2450064, 50000],   # 2x EXP Coupon (30 min)
    [2450223, 150000],  # 3x EXP Coupon (30 min)
]

# items sold with an expiry, in hours
EXPIRY_HOURS = {5450005: 30 * 24}

CONVENIENCE = [
    [5072000, 1300],    # Super Megaphone
    [5076000, 1300],    # Item Megaphone
    [5077000, 3900],    # Triple Megaphone
    [5133000, 200],     # Buff Freezer (keeps your buffs when you die)
    [5130000, 700],     # Safety Charm (no EXP lost when you die)
    [ItemConstants.RANDOM_CHAIR_BOX, 150000],
]

DAMAGE_SKIN_NX = 500000
SCISSORS_NX = 4000

# [at least this many, percent off]
BULK = [[100, 20], [50, 15], [10, 10]]
MAX_PER_PURCHASE = 1000

# Every damage skin, one item each, with its preview: resources/data/damage-skins.tsv (made from Item.wz and
# String/Consume.img).
SKINS_PER_PAGE = 25
SKIN_SEARCH, SKIN_ALL, SKIN_FULL, SKIN_UNIT, SKIN_NOT_OWNED = range(5)

TABS = [(InvType.EQUIP, "Equip"), (InvType.CONSUME, "Use"), (InvType.ETC, "Etc"), (InvType.INSTALL, "Set-up"),
        (InvType.CASH, "Cash")]


def fmt(n):
    return sm.formatNumber(str(n))


def discount(n):
    for least, pct in BULK:
        if n >= least:
            return pct
    return 0


def total(cost, n):
    return cost * n * (100 - discount(n)) // 100


def bulk_line():
    return "Bulk discount: " + ", ".join("{}+ #b{}%#k off".format(least, pct) for least, pct in reversed(BULK))


def most_affordable(cost, nx):
    n = min(MAX_PER_PURCHASE, nx * 100 // (cost * (100 - BULK[0][1])))
    while n > 0 and total(cost, n) > nx:
        n -= 1
    return n


def buy(itemId, cost):
    if not HeroicRules.allowsNxPurchase(HeroicRules.type(chr), itemId):
        sm.sendSayOkay("Enhancement items are not sold for NX in Heroic worlds.")
        return
    nx = chr.getNX()
    most = most_affordable(cost, nx)
    info = ItemData.getItemInfoByID(itemId)
    if info is not None and info.getSlotMax() == 1:
        # one per slot (Buff Freezers): no more than the free slots
        free = chr.getInventoryByType(info.getInvType()).getEmptySlots()
        if free < 1:
            sm.sendSayOkay("Please make some space in your inventory first.")
            return
        most = min(most, free)
    if most < 1:
        sm.sendSayOkay("You need #b{}#k NX for one #v{}# #t{}#.".format(fmt(cost), itemId, itemId))
        return
    n = sm.sendAskNumber("How many #v{}# #t{}#? #b{}#k NX each.\r\n{}\r\nYou have #b{}#k NX.".format(
        itemId, itemId, fmt(cost), bulk_line(), fmt(nx)), 1, 1, most)
    if n < 1:
        return
    price = total(cost, n)
    pct = discount(n)
    if pct > 0 and not sm.sendAskYesNo("{} #v{}# #t{}# for #b{}#k NX ({}% off {})?".format(
            n, itemId, itemId, fmt(price), pct, fmt(cost * n))):
        return
    if not HeroicRules.allowsNxPurchase(HeroicRules.type(chr), itemId):
        sm.sendSayOkay("That item is no longer available for NX.")
    elif itemId in EXPIRY_HOURS and not sm.canHoldSeparate(itemId, n):
        sm.sendSayOkay("Please make some space in your inventory first.")
    elif not sm.canHold(itemId, n):
        sm.sendSayOkay("Please make some space in your inventory first.")
    elif chr.getNX() < price:
        sm.sendSayOkay("You don't have enough NX.")
    else:
        chr.deductNX(price)
        if itemId in EXPIRY_HOURS:
            for i in range(n):
                sm.giveItemWithExpiry(itemId, EXPIRY_HOURS[itemId])
        else:
            sm.giveItem(itemId, n)
        sm.sendSayOkay("Here you go: {} #v{}# #t{}# for #b{}#k NX.".format(n, itemId, itemId, fmt(price)))


def item_menu(title, items):
    items = [entry for entry in items if HeroicRules.allowsNxPurchase(HeroicRules.type(chr), entry[0])]
    if not items:
        sm.sendSayOkay("These enhancement items are not sold for NX in Heroic worlds.")
        return
    text = "#e{}#n  (you have #b{}#k NX)\r\n{}\r\n\r\n#b".format(title, fmt(chr.getNX()), bulk_line())
    for i in range(len(items)):
        text += "#L{}##v{}# #t{}# - {} NX#l\r\n".format(i, items[i][0], items[i][0], fmt(items[i][1]))
    sel = sm.sendNext(text)
    if 0 <= sel < len(items):
        buy(items[sel][0], items[sel][1])


def enhancing():
    text = "Which kind of enhancing item?\r\n\r\n#b"
    for i in range(len(ENHANCING)):
        text += "#L{}#{}#l\r\n".format(i, ENHANCING[i][0])
    sel = sm.sendNext(text)
    if 0 <= sel < len(ENHANCING):
        item_menu(ENHANCING[sel][0], ENHANCING[sel][1])


def skin_catalog():
    from net.swordie.ms.loaders import DataTable
    # names go through str.format, which in Jython fails on anything outside ASCII
    return [(r.i("item"), [r.i("skin")] + list(r.ints("also")), r.b("unit"), r.b("sample"),
             r.str("name").encode("ascii", "ignore"))
            for r in DataTable.read("damage-skins").rows()]


def owns_skin(skins):
    # one look can have several skin IDs (a 30-day copy, a re-release): owning any of them counts
    acc = chr.getAccount()
    return acc is not None and any(acc.getDamageSkinBySkinID(s) is not None for s in skins)


def skin_preview(item):
    # info/sample: a picture of the skin's damage numbers (#f shows an image straight from the game data)
    return "#fItem/Consume/0{}.img/0{}/info/sample#".format(item // 10000, item)


def damage_skins():
    skins = skin_catalog()
    text = "Every damage skin is #b{}#k NX. Pick one to see its numbers before you buy.\r\n\r\n#b".format(
        fmt(DAMAGE_SKIN_NX))
    text += "#L{}#Search by name#l\r\n".format(SKIN_SEARCH)
    text += "#L{}#All skins ({})#l\r\n".format(SKIN_ALL, len(skins))
    text += "#L{}#Full numbers only ({})#l\r\n".format(SKIN_FULL, len([s for s in skins if not s[2]]))
    text += "#L{}#Unit skins: shorten big numbers ({})#l\r\n".format(SKIN_UNIT, len([s for s in skins if s[2]]))
    text += "#L{}#Ones my account doesn't have#l".format(SKIN_NOT_OWNED)
    sel = sm.sendNext(text)
    if sel == SKIN_SEARCH:
        query = sm.sendAskText("Skin name (or part of it):", "", 2, 30)
        if not query:
            return
        query = query.strip().lower()
        skins = [s for s in skins if query in s[4].lower()]
        title = "matching \"{}\"".format(query)
    elif sel == SKIN_ALL:
        title = "all"
    elif sel == SKIN_FULL:
        skins = [s for s in skins if not s[2]]
        title = "full numbers"
    elif sel == SKIN_UNIT:
        skins = [s for s in skins if s[2]]
        title = "unit"
    elif sel == SKIN_NOT_OWNED:
        skins = [s for s in skins if not owns_skin(s[1])]
        title = "not on your account"
    else:
        return
    if len(skins) == 0:
        sm.sendSayOkay("No damage skins found.")
        return
    skin_pages(skins, title)


def skin_pages(skins, title):
    start = 0
    while True:
        end = min(len(skins), start + SKINS_PER_PAGE)
        text = "Damage skins, {} ({}-{} of {}). #r(owned)#k marks ones your account has.\r\n\r\n#b".format(
            title, start + 1, end, len(skins))
        for i in range(start, end):
            item, skin, unit, sample, name = skins[i]
            text += "#L{}##v{}# {}{}{}#l\r\n".format(i, item, name, " #k(unit)#b" if unit else "",
                                                     " #r(owned)#b" if owns_skin(skin) else "")
        more = len(skins)
        if end < len(skins):
            text += "\r\n#L{}##dNext page#l".format(more)
        if start > 0:
            text += "\r\n#L{}##dPrevious page#l".format(more + 1)
        sel = sm.sendNext(text)
        if start <= sel < end:
            if not skin_offer(skins[sel]):
                return
        elif sel == more and end < len(skins):
            start = end
        elif sel == more + 1 and start > 0:
            start = max(0, start - SKINS_PER_PAGE)
        else:
            return


def skin_offer(entry):
    """Shows one skin's numbers and sells it. True goes back to the list."""
    item, skin, unit, sample, name = entry
    text = "#e{}#n{}\r\n\r\n".format(name, " (shortens big numbers to K/M/B)" if unit else "")
    text += skin_preview(item) if sample else "#v{}# (no preview image for this one)".format(item)
    text += "\r\n\r\n"
    if owns_skin(skin):
        text += "#rYour account already has this skin.#k\r\n"
    text += "#b{}#k NX (you have #b{}#k)\r\n\r\n#b#L0#Buy it#l\r\n#L1#Back to the list#l".format(
        fmt(DAMAGE_SKIN_NX), fmt(chr.getNX()))
    sel = sm.sendNext(text)
    if sel != 0:
        return sel == 1
    if chr.getNX() < DAMAGE_SKIN_NX:
        sm.sendSayOkay("You need #b{}#k NX for a damage skin.".format(fmt(DAMAGE_SKIN_NX)))
    elif not sm.canHold(item, 1):
        sm.sendSayOkay("Please make some space in your Use inventory first.")
    else:
        chr.deductNX(DAMAGE_SKIN_NX)
        sm.giveItem(item, 1)
        sm.sendSayOkay("Here you go: #v{}# #t{}#. Use it to apply the skin.".format(item, item))
    return False


def scissors():
    if chr.getNX() < SCISSORS_NX:
        sm.sendSayOkay("You need #b{}#k NX for that.".format(fmt(SCISSORS_NX)))
        return
    text = "Which tab is the item in?\r\n\r\n#b"
    for i in range(len(TABS)):
        text += "#L{}#{}#l\r\n".format(i, TABS[i][1])
    tab = sm.sendNext(text)
    if tab < 0 or tab >= len(TABS):
        return
    inv = chr.getInventoryByType(TABS[tab][0])
    items = [i for i in inv.getItemsNotInBag() if not i.isTradable() and not i.isAccountSharable()
             and not i.isBagItemOwner()]
    if len(items) == 0:
        sm.sendSayOkay("You have no untradable items in that tab.")
        return
    text = "Which item? Equips that allow it become tradable again. Everything else goes into your storage, and any " \
           "of your characters can take it back out here.\r\n\r\n#b"
    for item in items:
        text += "#L{}##i{}# #t{}##l\r\n".format(item.getBagIndex(), item.getItemId(), item.getItemId())
    item = inv.getItemBySlot(sm.sendNext(text))
    if item is None or item not in items:
        return
    if not sm.sendAskYesNo("Use #t5520001# on #i{}# #t{}# for #b{}#k NX?".format(
            item.getItemId(), item.getItemId(), fmt(SCISSORS_NX))):
        return
    if item.applyPsok(chr):
        chr.deductNX(SCISSORS_NX)  # only charged when it worked
        sm.sendSayOkay("Done!")


def scissors_take_out():
    # the storage window won't hand these out (they're untradable), so they come back out here
    trunk = chr.getAccount().getTrunk()
    # Heroic: the same storage rule as the storage window, so combat gear stays in storage
    world = HeroicRules.type(chr)
    items = [i for i in trunk.getItems() if not i.isTradable() and not i.isAccountSharable()
             and HeroicRules.allowsOrdinaryStorage(world, i)]
    if len(items) == 0:
        sm.sendSayOkay("There's nothing in your storage from #t5520001#.")
        return
    text = "Which item should come out?\r\n\r\n#b"
    for n in range(len(items)):
        item = items[n]
        text += "#L{}##i{}# #t{}# x{}#l\r\n".format(n, item.getItemId(), item.getItemId(), item.getQuantity())
    n = sm.sendNext(text)
    if n < 0 or n >= len(items) or items[n] not in trunk.getItems():
        return
    item = items[n]
    if chr.isOneOfAKindBlocked(item.getItemId(), item.getQuantity()):
        sm.sendSayOkay("#t{}# is one of a kind and you already have one. Put that one away first.".format(item.getItemId()))
        return
    if not chr.canHold(item, item.getQuantity()):
        sm.sendSayOkay("Please make some space in your inventory first.")
        return
    if not trunk.removeItem(item, item.getQuantity()):
        sm.sendSayOkay("#t{}# can't be taken out of storage here.".format(item.getItemId()))
        return
    chr.addItemToInventory(item.deepCopy())
    sm.sendSayOkay("Here you go: #i{}# #t{}#.".format(item.getItemId(), item.getItemId()))


sm.setSpeakerID(9100019)
power_menu = "#L0#Enhancing scrolls, flames & hammers#l\r\n#L1#Cubes & assist scrolls (Cash Shop prices)#l\r\n"
if HeroicRules.type(chr) == WorldType.Reboot:
    power_menu = "#L1#Cosmetic tools#l\r\n"
sel = sm.sendNext("Welcome to the NX shop! You have #b{}#k NX.\r\n{}\r\n\r\n#b"
                  "{}"
                  "#L5#Utility: resets, slots, storage & teleport#l\r\n"
                  "#L6#Pets#l\r\n"
                  "#L7#EXP coupons#l\r\n"
                  "#L2#Damage skins ({} NX)#l\r\n"
                  "#L3#Megaphones, Buff Freezers & more#l\r\n"
                  "#L4#Use #t5520001# on an item ({} NX)#l\r\n"
                  "#L8#Take a #t5520001# item out of storage#l".format(
                      fmt(chr.getNX()), bulk_line(), power_menu, fmt(DAMAGE_SKIN_NX), fmt(SCISSORS_NX)))
if sel == 0:
    enhancing()
elif sel == 1:
    item_menu("Cubes & assist scrolls", CUBES)
elif sel == 2:
    damage_skins()
elif sel == 3:
    item_menu("Megaphones & conveniences", CONVENIENCE)
elif sel == 4:
    scissors()
elif sel == 8:
    scissors_take_out()
elif sel == 5:
    item_menu("Utility", UTILITY)
elif sel == 6:
    item_menu("Pets", PETS)
elif sel == 7:
    item_menu("EXP coupons", BOOSTS)
