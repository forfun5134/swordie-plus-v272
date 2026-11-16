# 41103 Just Work It Out! 
HEENA = 2430009
PARAM_4 = 4
ALPHA = 2400005
BETA = 2400006
QUEST_ALERT = 1099

sm.setSpeakerType(4)
sm.setSpeakerID(HEENA)
sm.sendNext("Camila said sorry? Well, tell her it's too late! Also, I want my mechanical pencil back!")
sm.setParam(PARAM_4)
sm.setInnerOverrideSpeakerTemplateID(ALPHA)
sm.sendSay("Hey, kid, you can walk can't you? Do you know how many times you've sent us back and forth? Next time, you go and talk to her yourself, you inconsiderate little--")
sm.setParam(PARAM_4)
sm.setInnerOverrideSpeakerTemplateID(BETA)
sm.sendSay("Alpha. Chill. You're scaring Heena.")
sm.setParam(PARAM_4)
sm.setInnerOverrideSpeakerTemplateID(ALPHA)
sm.sendSay("I can't deal with this anymore, okay? Next time, you go meet her in person and talk face to face. Got it?")
sm.setParam(0)
sm.sendSay("Waaaaaah! I'm s-s-sorry! ")
sm.setQuestEx(QUEST_ALERT, "qid", str(parentID))
sm.completeQuest(parentID)
sm.giveExp(810000)
sm.dispose()
