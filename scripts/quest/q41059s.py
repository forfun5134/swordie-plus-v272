# 41059 Aldin Grows Brave 
ALDIN = 2420017
PARAM_2 = 2
QUEST_ALERT = 1099
SHABBY_HOUSE = 322000201

sm.setSpeakerType(4)
sm.setSpeakerID(ALDIN)
sm.sendNext("Ah... Sirin, are you sure you aren't an angel? No human can be this beautiful! I hope you didn't hurt your legs when you fell from the sky!")
sm.setParam(PARAM_2)
sm.sendSay("Oh, geez! Stop being a creepy stalker dude. Man up and tell her how you feel!")
sm.setParam(0)
sm.sendSay("Tell her how I feel? I'm so poor and ugly. A man like me is no match for Sirin... I can't... ")
sm.setParam(PARAM_2)
if sm.sendAskAccept2("Ugh, I see I'm going to have to take things into my own hands."):
    sm.setQuestEx(QUEST_ALERT, "qid", str(parentID))
    sm.startQuest(parentID)
    sm.sendNext("Listen dude. I'm going to collect some #r#t4033906##k items for you to give her as a gift. Then you can tell her how you feel!")
    sm.warp(SHABBY_HOUSE)
sm.dispose()
