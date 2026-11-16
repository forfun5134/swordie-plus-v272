# 17523 [Gollux] The Cracks of Corruption
PARAM_4 = 4
MOUNTAIN_MUMUR = 9401168
PARAM_2 = 2
PARAM_3 = 3
QUEST_ALERT = 1099
HEART_TREE_GUARDIAN_GROVE = 863000110

sm.setSpeakerType(3)
sm.setParam(PARAM_4)
sm.setInnerOverrideSpeakerTemplateID(MOUNTAIN_MUMUR)
sm.sendNext("Muuuu!")
sm.setParam(PARAM_2)
sm.sendSay("Eek! Huh? Uh, what kind of animal IS that?")
sm.sendSay("It's got stuff on its back... Hmm, seems like maybe its domesticated...")
sm.sendSay("I sense a darkness emanating from some of the items it's carrying... It feels like... like what I felt in the Phantom Forest!")
sm.setParam(PARAM_4)
sm.setInnerOverrideSpeakerTemplateID(MOUNTAIN_MUMUR)
sm.sendSay("Muuu! Muuuu!")
sm.setParam(PARAM_2)
sm.sendSay("What's your problem? Stop tugging on my clothes! Huh, do you want me to follow you, little guy?")
if not sm.sendAskYesNo("Okay, now I'm being led into Phantom Forest by a strange animal. Great! It doesn't SEEM evil, though... Should I follow it and see where it wants to lead me?\r\n\r\n#b(You will be automatically moved upon accepting.)"):
    sm.dispose()
sm.setParam(PARAM_3)
sm.sendNext("I have no idea what's going on with this creature or who it belongs to... But why not? I'll follow it!")
sm.setQuestEx(QUEST_ALERT, "qid", str(parentID))
sm.startQuest(parentID)
sm.warp(HEART_TREE_GUARDIAN_GROVE)
sm.dispose()
