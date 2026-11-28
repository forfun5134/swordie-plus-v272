# Lethe story: [Lethe] An End to Gray Days. Start
execfile("scripts/quest/_lethe_story.py")
QUEST_37211 = 37211

sm.setSpeakerType(3)
sm.setParam(BOX_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(lethe())
if not sm.sendAskYesNo("#face0##fc0xFFbfbfbf#(This safe shall protect my dominium\r\nonce I have sealed it with the proper spell.)"):
    sm.dispose()
sm.startQuest(QUEST_37211)
sm.setQuestEx(HINT_RECORD, "14", "h1")
sm.reservedEffectRepeat("Map/Obj/guide.img/tutorial/key/8", True, False, 85, -145, 1)
