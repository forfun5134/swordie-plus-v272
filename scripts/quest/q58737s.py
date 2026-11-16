# 58737 [Mushroom Shrine Tales] Unholy Water - start
SPOOKY_SPECTER = 9112008
PARAM_4 = 4

sm.setSpeakerType(4)
sm.setSpeakerID(SPOOKY_SPECTER)
sm.setParam(PARAM_4)
sm.setInnerOverrideSpeakerTemplateID(SPOOKY_SPECTER)
sm.sendNext("Ah-ha-ha.... do you need my help?")
sm.sendSay("#b#t4034857##k? I'm sure I could sneak you a bottle if you bring me #i4034859#  #b#t4034859##k x20. You can get some if you head to the right.")
sm.startQuest(parentID)
sm.dispose()
