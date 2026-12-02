# id 58914 ([Hieizan Temple] Sad Little Boy), field 811000014
sm.setSpeakerID(9130107) # Mysterious Boy
sm.setParam(4)
sm.setInnerOverrideSpeakerTemplateID(9130107) # Mysterious Boy
sm.sendNext("Did you really find my bag?")
sm.sendSay("Thank you! Thank you so much.")
if sm.completeQuest(parentID):
    sm.consumeItem(4034131)
    sm.createQuestWithQRValue(18418, "B=35645")
