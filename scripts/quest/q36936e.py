# The Black Scroll (36936, Aran), end - Mr. Do (2090004). The scroll is restored with Jin Jin's Special Ink (36937:
# "open the Hanging Scroll and pour the Special Ink over it"); the quest checks its record 36958 = 800 (Check.img), 100
# for each of the 8 inks. As with 21742, the scroll can't be opened from the inventory on this server, so the ink is
# poured when the scroll is brought back.
SCROLL, INK, REC = 4220200, 4037300, 36958
if sm.hasQuest(parentID):
    if sm.getQRValue(REC) != "800" and sm.hasItem(INK) and sm.hasItem(SCROLL):
        sm.consumeItem(INK, sm.getQuantityOfItem(INK))
        sm.setQRValue(REC, "800", False)
    if not sm.questEndDialogue(parentID, 2090004):
        sm.questStopDialogue(parentID, 1, 2090004)
sm.dispose()
