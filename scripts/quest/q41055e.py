# 41055 Schegerazade's First Riddle - end
SCHEGERAZADE = 2420003
SECOND_RIDDLE = 41056
QUEST_ALERT = 1099
RIGHT_ANSWER = "water"
PARAM_2 = 2

sm.setSpeakerType(4)
sm.setSpeakerID(SCHEGERAZADE)
answer = sm.sendAskText("You have an answer? Then, tell me. What is the most #rprecious thing in the desert#k?", "", 0, 20)
while answer.lower() != RIGHT_ANSWER:
    answer = sm.sendAskText("You have an answer? Then, tell me. What is the most #rprecious thing in the desert#k?", "", 0, 20)
sm.completeQuest(parentID)
sm.giveExp(640000)
sm.sendNext("That's right, water is the most precious thing in the desert. You're much smarter than I thought.")
sm.sendSay("Then, it's time for the second riddle. Bring me the #bshiniest thing in all Ariant#k.")
sm.setQuestEx(QUEST_ALERT, "qid", str(SECOND_RIDDLE))
sm.startQuest(SECOND_RIDDLE)
sm.setParam(PARAM_2)
sm.sendSay("(How should I know what the shiniest thing is? Maybe the people in Ariant'll know. I'll ask around... She never said I couldn't.)")
sm.dispose()
