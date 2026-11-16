# 993167503 Darkheart Workshop: Edea's thanks, the end of [Heliseum] Counterattack (38856).
execfile("scripts/quest/_heliseum_nova.py")

EDEA_SCENE = 3001125
QUEST = 38856

if sm.hasQuest(QUEST) and not sm.hasQuestCompleted(QUEST):
    thought("(The Specters seem to be thinning out. I wonder how everyone else is doing. I should go take a look.)")
    scene(EDEA_SCENE, BOX, "#face0#You're here! We got rid of all the Specters at the black market!")
    scene(EDEA_SCENE, BOX, "#face0#Your help flanking their forces was invaluable. Thank you.")
    scene(EDEA_SCENE, BOX, "#face0#And now, the time to reclaim the castle has finally come.")
    sm.setQuestEx(QUEST, "dir", "1")
    sm.completeQuest(QUEST)
    sm.warp(DOWNTOWN_BLACK_MARKET)
sm.dispose()
