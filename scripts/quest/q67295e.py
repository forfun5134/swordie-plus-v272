# 67295 [Sia Astelle] The Power of Starlight 2 - end
SIA_LINE = 45
STORY_LINE = 37
STAR_GUARDIAN = 1143437
THE_STAR_GUARDIAN = 68206
SIA_ASTELLE = 9402210
SIRIUS = 9402216

sm.giveItem(STAR_GUARDIAN)
sm.completeQuest(parentID)
sm.setParam(SIA_LINE)
sm.setInnerOverrideSpeakerTemplateID(SIA_ASTELLE)
sm.sendNext("#face10#I think I understand.")
sm.startQuest(THE_STAR_GUARDIAN)
sm.completeQuest(THE_STAR_GUARDIAN)
sm.setParam(STORY_LINE)
sm.setInnerOverrideSpeakerTemplateID(SIRIUS)
sm.sendSay("#face0#Oort is a peaceful place... but I have a strange dread that you may soon have many reasons to call upon the power of the stars. Remember what I've told you, Sia.")
sm.setParam(SIA_LINE)
sm.setInnerOverrideSpeakerTemplateID(SIA_ASTELLE)
sm.sendSay("#face11#I will.")
sm.dispose()
