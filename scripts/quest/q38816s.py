# 38816 [Heliseum] Liberating Some Armor
HARPOON = 3001008
FOREST_OF_CHOICES = 401010010

sm.setSpeakerType(4)
sm.setSpeakerID(HARPOON)
sm.sendNext("The next supply we need is armor. I was worried about where to get lumber to make armor, but #ba great hero#k gave me a great idea. If we can't find it, we'll steal it!")
if sm.sendAskAccept2("Can you defeat the #rSpecter Shieldbearers#k in the #bForest of Choices#k and get about #t4000730:# x10#k. Haha, good luck!\r\n\r\n#e#r* If you accept, you will move to the relevant field.#k"):
    sm.startQuest(parentID)
    sm.warp(FOREST_OF_CHOICES)
sm.dispose()
