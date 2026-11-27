# Staff on a Heroic world holding several Victoria Monsterblooms: how many to open (bloomSlot = the item's slot).
from net.swordie.ms.client.character import HeroicMonsterCollection

MAX_AT_ONCE = 100

held = sm.getQuantityOfItem(parentID)
most = min(held, MAX_AT_ONCE)
if most < 1:
    sm.dispose()
else:
    count = sm.sendAskNumber("How many #b#t" + str(parentID) + "##k would you like to open?\r\n"
                             "(You have #b" + str(held) + "#k. Up to " + str(most) + " at a time.)", most, 1, most)
    count = min(count, sm.getQuantityOfItem(parentID), MAX_AT_ONCE)
    run = HeroicMonsterCollection.openBlooms(chr, bloomSlot, parentID, count)
    if run.opened() == 0:
        if run.stop() is not None:
            HeroicMonsterCollection.tell(chr, run.stop())
    else:
        sm.chat("Opened " + str(run.opened()) + " Monsterbloom(s): " + str(run.added()) + " new monster(s) added, "
                + str(run.opened() - run.added()) + " already in your Monster Collection.")
        if run.stop() is not None:
            HeroicMonsterCollection.tell(chr, run.stop())
    sm.dispose()
