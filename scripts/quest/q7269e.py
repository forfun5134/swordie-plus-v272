# 7269 [Monster Collection] Monster Collector
MAPLE_ADMINISTRATOR = 9010000
QUEST_18822 = 18822

sm.setSpeakerType(4)
sm.setSpeakerID(MAPLE_ADMINISTRATOR)
if sm.sendAskYesNo("You've filled up your Monster Collection using Monsterbloom!"):
    sm.completeQuest(parentID)
    sm.setQuestEx(QUEST_18822, "q7269", "end")
    sm.sendNext("You can complete your Monster Collection either by defeating monsters or by using Monsterbloom. Refer to the Help section in your collection book if you have any questions. Good luck!")
sm.dispose()
