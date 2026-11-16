# 67294 [Sia Astelle] Guide of the Stars - end
SIA_LINE = 45
SIA_ASTELLE = 9402210

sm.setSpeakerType(3)
sm.setParam(SIA_LINE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(SIA_ASTELLE)
sm.sendNext("#face10#Yes. Now that everything really has returned to its proper place.")
sm.sendSay("#face10#Much has happened...\r\nI will no longer bind myself to the prophecy of the thirteenth constellation...but my commitment to serving as the Guide of the Stars is stronger than ever.")
sm.completeQuest(parentID)
sm.addLevel(1)
sm.dispose()
