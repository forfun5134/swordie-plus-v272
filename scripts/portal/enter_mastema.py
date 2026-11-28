# Hidden portal by the fountain in Edelstein Park 2 (310020100) to Mastema's room (931050110).
# The Demon's 3rd and 4th job quests follow its class (from knightranger, MR !22).
sm.setDemonJobPath()

if sm.hasQuest(23210):
    sm.warpInstanceIn(931050100)
elif sm.hasQuest(23211):
    sm.warp(931050110)
elif sm.hasQuest(23213) or sm.hasQuestCompleted(23213):
    sm.warp(931050110, 1)
