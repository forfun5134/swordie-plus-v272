# 36333 Resonance of the Mysterious Voice - after the voice; the player goes to the Chief's Residence in El Nath
# for the 4th job
SELF_CLOSEABLE = 548
PLAYER = sm.getExplorerStorySpeaker()
EXP_REWARD = 401322
CHIEF_S_RESIDENCE = 211000001

sm.setSpeakerType(3)
sm.setParam(SELF_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(PLAYER)
sm.sendNext("#face0#(That voice again... 'Lead me to my fate'? What does that mean?)")
sm.sendSay("#face0#(I feel this energy all over. I should go to the Job Instructor.)")
if sm.completeQuest(parentID):
    sm.giveExp(EXP_REWARD)
    sm.warp(CHIEF_S_RESIDENCE)
sm.dispose()
