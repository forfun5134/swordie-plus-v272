# 36735 West Sanctum Patrol - end (Cartalion, 3000000). The hand-in needs record dir=end, which q36735s sets when you
# accept; a character who took the quest before that script existed never got it, so the hand-in sets it too.
WEST_SANCTUM_PATROL = 36735

if sm.getQuestEx(WEST_SANCTUM_PATROL, "dir") != "end":
    sm.setQuestEx(WEST_SANCTUM_PATROL, "dir", "end")
sm.questEndDialogue(parentID, 3000000)
sm.dispose()
