# id 37910 ([Sellas] Voyage to the Bottom), field 450016060
sm.setSpeakerType(3)
sm.setParam(36)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(3003502) # Shubert
sm.sendNext("#face0#Well, that was a dead end. Whatever we're after is deeper down.")
sm.setSpeakerType(4)
sm.setSpeakerID(3004806) # Shubert
if sm.sendAskYesNo("#face0#Let's head back to #b#m450016000:##k and get ready to go deeper."):
    sm.startQuest(parentID)
    sm.setQuestEx(37900, {"06": "h0", "12": "h0", "17": "h0", "04": "h1", "10": "h1"})
