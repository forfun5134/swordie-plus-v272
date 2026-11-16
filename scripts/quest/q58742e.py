# 58742 [Mushroom Shrine Tales] Alms for the Dead - end
BORED_LOOKING_SPECTER = 9112007
PARAM_16 = 16
PARAM_4 = 4
PARAM_5 = 5
PARAM_17 = 17

sm.setSpeakerType(4)
sm.setSpeakerID(BORED_LOOKING_SPECTER)
sm.setParam(PARAM_16)
sm.sendNext("Uh...")
sm.setParam(PARAM_4)
sm.setInnerOverrideSpeakerTemplateID(BORED_LOOKING_SPECTER)
if not sm.sendAskYesNo("Ahem! Ahem!\r\n(Give the specter money?)"):
    sm.dispose()
if sm.getMesos() < 500000:
    sm.dispose()
sm.deductMesos(500000)
sm.setParam(PARAM_5)
sm.setInnerOverrideSpeakerTemplateID(BORED_LOOKING_SPECTER)
sm.sendNext("Ehehe, yes, yes. Now we're speaking the same language. So, what is it that you wanted to know?")
sm.setParam(PARAM_17)
sm.sendSay("Where did you come from?")
sm.setParam(PARAM_5)
sm.setInnerOverrideSpeakerTemplateID(BORED_LOOKING_SPECTER)
sm.sendSay("I came from Honnou-ji in the west. In life, I served under the great Lady Kubinashi. In death, I serve her still.")
sm.setParam(PARAM_17)
sm.sendSay("Kubinashi?")
sm.setParam(PARAM_5)
sm.setInnerOverrideSpeakerTemplateID(BORED_LOOKING_SPECTER)
sm.sendSay("I know you've only been around for a single lifetime, so I'll forgive your ignorance. Kubinashi is our leader.")
sm.setParam(PARAM_17)
sm.sendSay("What do you mean?")
sm.setParam(PARAM_5)
sm.setInnerOverrideSpeakerTemplateID(BORED_LOOKING_SPECTER)
sm.sendSay("Enough! Boring as they are, I must attend to my duties. Besides, you utterly repulse me. Shed that fleshy meat-bag of yours and then I'll help you. Ehehe.")
sm.setParam(PARAM_17)
sm.sendSay("......")
sm.completeQuest(parentID)
sm.dispose()
