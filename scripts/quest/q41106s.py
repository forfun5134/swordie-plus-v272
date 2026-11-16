# 41106 Fresh Milk
DAIRY_COW = 2430016
PARAM_2 = 2
QUEST_ALERT = 1099
HAYSTACK = 2430017
HAY = 4033819

sm.setSpeakerType(4)
sm.setSpeakerID(DAIRY_COW)
sm.setParam(PARAM_2)
sm.sendNext("Great, I'm playing milkmaid now...")
sm.setParam(0)
sm.sendSay("Moo! Moo!")
sm.setParam(PARAM_2)
sm.sendSay("Can't be THAT hard. Just pull this and tug that...")
sm.setParam(0)
sm.sendSay("Moo! Moo!")
sm.setParam(PARAM_2)
sm.sendSay("Why isn't any milk coming out? Hey, cow, are you hungry or something? Maybe if I feed it some #rHay#k.")
sm.setQuestEx(QUEST_ALERT, "qid", str(parentID))
sm.startQuest(parentID)
sm.setSpeakerID(HAYSTACK)
sm.setParam(0)
sm.giveItem(HAY)
sm.sendNext("You got a Bundle of Hay from a Haystack.")
sm.dispose()
