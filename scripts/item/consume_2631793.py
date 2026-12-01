# Cafe Hiring Flyer (2631793), [Home] Baristas Wanted (65437): posted in Henesys (chk1) and Kerning City (chk2), the
# quest's two objectives (Quest.wz Check; the item and the towns from the community Housing Info Sheet). Which maps
# count isn't known: the two town maps. Placeholder message.
QUEST = 65437
TOWNS = {100000000: "chk1", 103000000: "chk2"}
key = TOWNS.get(sm.getFieldID())
if not sm.hasQuest(QUEST):
    sm.chat("There's no reason to post this flyer now.")
elif key is None:
    sm.chat("Post the flyer in Henesys or Kerning City.")
elif sm.getQRValue(QUEST, key) == "1":
    sm.chat("You already posted a flyer here.")
else:
    sm.setQRValue(QUEST, key, "1")
    sm.chat("You posted the Cafe Hiring Flyer.")
sm.dispose()
