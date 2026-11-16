# 36845 [Heliseum] To Pantheon - end
BOX_CLOSEABLE = 36
BELDAR = 3001152
REN = 3006670
EXP_REWARD = 637393

sm.setSpeakerType(3)
sm.setParam(BOX_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(BELDAR)
sm.sendNext("#face0#You must be Ren from the Maple Alliance. I've been waiting for you.")
sm.setInnerOverrideSpeakerTemplateID(REN)
sm.sendSay("#face7#Yes.")
sm.setInnerOverrideSpeakerTemplateID(BELDAR)
sm.sendSay("#face0#Hm, not one to trade words, I see. Still, I must thank you for coming to our aid.")
sm.completeQuestNoRewards(parentID)
sm.giveExp(EXP_REWARD)
sm.dispose()
