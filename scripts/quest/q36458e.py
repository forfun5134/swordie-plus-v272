# 36458 Combat Technique - end (Kiku)
FEATHER = 4036882
FEATHER_COUNT = 3
BOX_CLOSEABLE = 36
KIKU = 1541142

sm.setSpeakerType(3)
sm.setParam(BOX_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(KIKU)
sm.sendNext("#face0#Not bad. You're almost on par with the knights in training.")
# complete first: completeQuest checks Check.img's items (the feathers), so taking them beforehand failed the
# completion. Act.img doesn't remove them, so they are taken here once the quest is done.
if sm.completeQuest(parentID):
    sm.consumeItem(FEATHER, FEATHER_COUNT)
sm.dispose()
