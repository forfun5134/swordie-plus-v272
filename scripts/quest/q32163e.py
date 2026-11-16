# 32163 [Riena Strait] Maybe I Shouldn't Have Gotten a Boat - end
LUMBER = 4030022
LUMBER_QUESTS = [32164, 32165, 32166]

sm.setSpeakerID(1510005)
sm.sendNext("Let me see the lumber!")
for quest in LUMBER_QUESTS:
    sm.completeQuestNoRewards(quest)
sm.completeQuest(parentID)
sm.consumeItem(LUMBER, len(LUMBER_QUESTS))
sm.sendSayOkay("Not bad, shrimp! You're pretty good at sailing.\r\n\r\n#b#e(Talk to Putan and start the mission.)#k")
sm.dispose()
