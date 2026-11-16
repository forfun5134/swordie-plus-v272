# 36846 [Heliseum] Heliseum Reclamation HQ - end
BOX_CLOSEABLE = 36
TIRON = 3001142
EXP_REWARD = 443048

sm.setSpeakerType(3)
sm.setParam(BOX_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(TIRON)
sm.sendNext("#face0#Ah, you must be the hero from the Maple Alliance. Beldar just told me you'd be coming. I'm Tiron.")
sm.sendSay("#face0#The Specter army just took us by surprise, and Heliseum Reclamation HQ is falling apart.")
sm.sendSay("#face0#I'm sorry, I need a moment.")
sm.completeQuestNoRewards(parentID)
sm.giveExp(EXP_REWARD)
sm.dispose()
