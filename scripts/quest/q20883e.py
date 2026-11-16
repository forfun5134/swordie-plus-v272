# Knight's Qualification (20883): Cygnus dubs the Knight an Advanced Knight and advances the job
BOX_CLOSEABLE = 36
CYGNUS = 1541130
ADVANCED_KNIGHT_MEDAL = 1142068

sm.setSpeakerType(3)
sm.setParam(BOX_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(CYGNUS)
if sm.sendAskAccept2("#face0#A new power for you...") and sm.canHold(ADVANCED_KNIGHT_MEDAL):
    sm.giveItem(ADVANCED_KNIGHT_MEDAL)
    sm.jobAdvance(sm.getChr().getJob() + 1)
    sm.completeQuestNoRewards(parentID)
    sm.sendNext("#face0#I, Empress Cygnus, dub you an #badvanced knight#k of the Cygnus Knights.")
sm.dispose()
