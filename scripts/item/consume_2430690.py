# [Pet Box] Blackheart
# 2430690

petBox = 2430690
blackheart = 5000217

if sm.canHold(blackheart):
    chr.consumeItem(petBox, 1)
    sm.showQuestItemEffect(petBox, -1)
    chr.addItemToInventory(blackheart, 1)
    sm.showQuestItemEffect(blackheart, 1)
    sm.chatScript("[Pet] Blackheart obtained!")
else:
    sm.sendSayOkay("Please check if you have room in your Cash inventory.")
