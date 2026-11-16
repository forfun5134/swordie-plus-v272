# 32644 [Grand Athenaeum] Arin About - end
PARAM_5 = 5
PARAM_17 = 17
ARIN = 2510029

sm.setSpeakerType(3)
sm.setParam(PARAM_5)
sm.setInnerOverrideSpeakerTemplateID(ARIN)
sm.sendNext("Merc... Get out of here. It's dangerous.")
sm.setParam(PARAM_17)
sm.sendSay("I got rid of all the Omens. Don't worry.")
sm.setParam(PARAM_5)
sm.setInnerOverrideSpeakerTemplateID(ARIN)
sm.sendSay("That's not it... There was another Omen... Bigger than any I've seen.")
sm.sendSay("Just... Just go... Away from... #e'There'#n...\r\n\r\n#b(Arin fell unconscious. There? What does she mean...?)#k")
if sm.completeQuest(parentID):
    sm.giveExp(77904)
sm.dispose()
