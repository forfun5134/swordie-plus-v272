# Air Vent D-77 (OMNI-CLN): back to the Pilothouse, the vent's forced return
# GMS v272 2356 Channel 1 24:36:05.066 (OMNI-CLN defeated): speaker type 3, no NPC, param 0x38, color 1
others = [c for c in sm.getField().getChars() if c.getId() != chr.getId()]
if not sm.hasMobsInField():
    question = "Return to your previous location?"
elif others:
    question = "Would you like to leave the fight? Your party will continue without you."
else:
    question = "Would you like to leave the fight? The fight will be lost."
sm.setSpeakerID(0)
sm.flipSpeaker()
sm.flipDialoguePlayerAsSpeaker()
sm.setBoxChat()
sm.setColor(1)
sm.setSpeakerType(3)
if sm.sendAskYesNo(question):
    sm.warpInstanceOut(221030900)
sm.dispose()
