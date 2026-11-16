# 58743 [Mushroom Shrine Tales] A Deal with the Dead - start
SPOOKY_SPECTER = 9112008
PARAM_16 = 16
PARAM_4 = 4

sm.setSpeakerType(4)
sm.setSpeakerID(SPOOKY_SPECTER)
sm.setParam(PARAM_16)
sm.sendNext("Excuse me...")
sm.setParam(PARAM_4)
sm.setInnerOverrideSpeakerTemplateID(SPOOKY_SPECTER)
sm.sendSay("Oh? A real live Human? What daring!")
sm.setParam(PARAM_16)
sm.sendSay("I wanted to ask about the 'miracles' Nue performed.")
sm.setParam(PARAM_4)
sm.setInnerOverrideSpeakerTemplateID(SPOOKY_SPECTER)
sm.sendSay("Miracles?")
sm.setParam(PARAM_16)
sm.sendSay("Yes... Something about Unholy Water and ascension?")
sm.setParam(PARAM_4)
sm.setInnerOverrideSpeakerTemplateID(SPOOKY_SPECTER)
sm.sendSay("Ahaha. A favor for a favor. Those specters outside think they're spookier than ME! Teach those #o9400037#s a lesson, and while you're at it, bring me #i4034856#  #b#t4034856##k x60. The #o9400037#s are outside the Grotto in #m800022120#. Do that and I'll answer your questions.")
sm.startQuest(parentID)
sm.dispose()
