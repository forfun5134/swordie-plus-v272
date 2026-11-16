# Guild Castle : Duke's Office (870001008) - Grader answers the hunt and steps in himself
HUNT_QUEST = 66656
PREVIOUS_QUEST = 66655
OFFICE = 870001001
PUPPET_FIGHT = 870001110
BOX = 37
GRADER = 9401596

if not sm.hasQuestCompleted(PREVIOUS_QUEST) or sm.hasQuest(HUNT_QUEST) or sm.hasQuestCompleted(HUNT_QUEST):
    sm.warp(OFFICE)
    sm.dispose()
sm.lockInGameUI(True, False)
sm.removeAdditionalEffect()
sm.blind(True, 255, 0, 0, 0, 0)
sm.blind(True, 255, 0, 0, 0, 0, 2)
sm.setSpeakerType(3)
sm.setParam(BOX)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(GRADER)
sm.sendNext("#face1#Oh, you're not bad. I will face you myself if that is what you want!")
sm.lockInGameUI(False, True)
sm.warpInstanceIn(PUPPET_FIGHT, 0)
sm.dispose()
