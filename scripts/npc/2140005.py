# Strange Ornate Chest (2140005) and its shop in Somewhere in the Temple.
from net.swordie.ms.world.field import StrangeOrnateChest

if sm.getFieldID() == StrangeOrnateChest.SHOP_FIELD:
    offers = [(quest, item) for quest, item in [(3546, 4033169), (3547, 4033170)]
              if sm.hasQuest(quest) and not sm.hasItem(item)]
    if offers:
        choices = "\r\n".join("#L{0}##v{1}# #t{1}# (1 meso)#l".format(index, item)
                              for index, (_, item) in enumerate(offers))
        choice = sm.sendNext(choices)
        if 0 <= choice < len(offers):
            StrangeOrnateChest.buyQuestItem(chr, offers[choice][0])
    else:
        sm.chat("There are no quest items available to purchase.")
elif StrangeOrnateChest.canEnter(chr):
    chr.setOrnateChestEntrance(sm.getFieldID())
    sm.warp(StrangeOrnateChest.SHOP_FIELD)
sm.dispose()
