# Testing: "!script npc homeUnlockAll" unlocks every Home building type and customization, then fills the furnishing
# storage with one of each furniture of a collection you pick (the storage holds 72, GMS FurnitureMaxSlotCount, so one
# collection at a time). Re-enter your Home to see them.
from net.swordie.ms.client.character.home import Home, HomeShopping

done = Home.unlockEverything(chr)
names = {"Henesys": "Mushroom House", "Ethnic": "Old World", "Antique": "Period", "LithCafe": "Townhouse"}
collections = list(HomeShopping.COLLECTIONS.get())
menu = "Unlocked %d building types and %d customizations. Which collection's furniture should go into your " \
       "furnishing storage?\r\n" % (done[0], done[1])
for i, c in enumerate(collections):
    menu += "\r\n#L%d# #b%s (%d)#k#l" % (i, names.get(c.name(), c.name()), len(c.items()))
pick = sm.sendNext(menu)
if 0 <= pick < len(collections):
    added = 0
    for item in collections[pick].items():
        if Home.hasFurnishing(chr, item):
            continue
        if not Home.addToStorage(chr, item):
            sm.sendNext("Your furnishing storage is full (%d added). Place or delete some, then run this again." % added)
            break
        added += 1
    else:
        sm.sendNext("Added %d furniture to your furnishing storage." % added)
sm.dispose()
