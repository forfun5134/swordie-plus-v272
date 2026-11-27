# 36329 The Mysterious Voice Returns - after the voice; the player goes to the Job Instructor, who gives the 3rd job
# quest (Chiefs of El Nath)
SELF_CLOSEABLE = 548
PLAYER = sm.getExplorerStorySpeaker()
EXP_REWARD = 28452

sm.setSpeakerType(3)
sm.setParam(SELF_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(PLAYER)
sm.sendNext("#face0#(That voice again... I can sense a new kind of power.)")
sm.sendSay("#face0#(I should go see the Job Instructor.)")
if sm.completeQuest(parentID):
    sm.giveExp(EXP_REWARD)
    instructor = sm.getExplorerInstructorMap()
    if instructor != 0:
        sm.warp(instructor)
sm.dispose()
