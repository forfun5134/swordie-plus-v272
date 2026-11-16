# 36826 [Ren] Harbored Resentment - start
FLORA_SOLDIER_HAT = 1006861
REN = 3006670
KARMAN = 3006674

sm.setSpeakerType(3)
sm.setParam(36)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(KARMAN)
sm.sendNext("#face1#Good, you're here. A job just came in, and it's a hot one.")
sm.sendSay("#face1#I'm sure you've seen that the High Flora are in town for their annual tithe. Well, the commander this year is a real up-and-comer. Rather than sit back and let the city council fawn over him, he took it upon himself to inspect the market docks as soon as he arrived. Caused quite the stir.")
sm.sendSay("#face1#There was a kid in the crowd with more heart than sense. Spoke his mind and got himself dragged off for his troubles.")
sm.sendSay("#face1#I need you to infiltrate the Flora ship while it's still in the harbor and figure out what they've done with him.")
sm.sendSay("#face1#Find out if he's alive, if you can, and where in the ship they're keeping him, and then report back to me.")
sm.setInnerOverrideSpeakerTemplateID(REN)
sm.sendSay("#face0#You just want me to find him? I might be able to get him out.")
sm.setInnerOverrideSpeakerTemplateID(KARMAN)
sm.sendSay("#face1#No... Vallora is balanced on the edge of a knife. The city's freedom, such as it is, depends on staying beneath the High Flora's suspicions. If the kid escapes while the ship's in harbor, that commander will have his soldiers out combing the city.")
sm.sendSay("#face1#And if that happens... Well, too many people have lost too much. It would only be a matter of time before there was blood in the streets and an army at our gates.")
sm.sendSay("#face1#Still. If you only have the freedom to look the other way when people are being imprisoned and killed, what good is being free? This guild was founded so that no matter what trouble they faced, the people of Vallora could always depend on their fellow travelers.")
if not sm.sendAskYesNo("#face1#So... Will you take the job? It won't be easy, but I know you can pull it off. And once you find the kid, we'll know where to send the rescue party after the ship leaves."):
    sm.dispose()
sm.setSpeakerType(3)
sm.sendNext("#face1#Here. We helped a Flora deserter a while back, and I still have his uniform. You should be able to board the ship if you wear it. But be careful.")
sm.startQuest(parentID)
sm.giveItem(FLORA_SOLDIER_HAT)
sm.dispose()
