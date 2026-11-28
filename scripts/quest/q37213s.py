# Lethe story: [Lethe] Waiting in Reverie. Start
execfile("scripts/quest/_lethe_story.py")
QUEST_37213 = 37213

sm.setSpeakerType(3)
sm.setParam(BOX_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(lethe())
sm.sendNext("#face0##fc0xFFbfbfbf#(At last, my preparations are complete...\r\nIt's time to know the peace of endless sleep.)")
sm.startQuest(QUEST_37213)
sm.reservedEffectRepeat("Map/Obj/guide.img/tutorial/key/7", True, False, 620, -130, 1)
