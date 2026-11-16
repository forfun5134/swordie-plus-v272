# 32132 [Ellinel Fairy Academy] Security Guard - end
ELLINEL_BRACELET = 1082533
HEADMISTRESS_IVANA = 1500001
PARAM_4 = 4

sm.setSpeakerType(4)
sm.setSpeakerID(HEADMISTRESS_IVANA)
sm.setParam(PARAM_4)
sm.setInnerOverrideSpeakerTemplateID(HEADMISTRESS_IVANA)
sm.sendNext("Thank you for waiting.")
sm.sendSay("The students made you this flower bracelet.\r\n\r\nI know it's not the best work, but please don't tell them that.")
sm.completeQuest(parentID)
sm.giveItem(ELLINEL_BRACELET)
sm.dispose()
