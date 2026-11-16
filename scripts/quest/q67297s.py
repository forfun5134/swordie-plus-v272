# 67297 [Sia Astelle] Those Who Serve Providence - start
STORY_LINE = 37
SIA_LINE = 45
BRILLIANT_METEOR_SHOWER = 1143438
TWILIGHT_COMPASS = 1352871
BRILLIANT_METEOR_SHOWER_207 = 68207
ALGOL = 9402185
SIA_ASTELLE = 9402210

sm.jobAdvance(18210)
sm.giveItem(BRILLIANT_METEOR_SHOWER)
sm.giveAndEquip(TWILIGHT_COMPASS)
sm.completeQuestNoRewards(parentID)
sm.setParam(STORY_LINE)
sm.setInnerOverrideSpeakerTemplateID(ALGOL)
sm.sendNext("#face0#Looks like you've gotten a little better at harnessing the power of starlight, Sia! You still have a long way to go to impress me, though!")
sm.startQuest(BRILLIANT_METEOR_SHOWER_207)
sm.completeQuest(BRILLIANT_METEOR_SHOWER_207)
sm.sendSay("#face0#It looks like you should be able to draw upon even greater starlight to fight!")
sm.sendSay("#face0#If you need help making trouble, I suppose I can lend you a hand. I mean, if you REALLY want to show your enemies who's boss!")
sm.setParam(SIA_LINE)
sm.setInnerOverrideSpeakerTemplateID(SIA_ASTELLE)
sm.sendSay("#face10#Thank you, Algol. I'll call you when I need help.")
sm.dispose()
