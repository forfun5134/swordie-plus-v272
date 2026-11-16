# Lethe story: [Lethe] Unto the Breach. End
execfile("scripts/quest/_lethe_story.py")
STORY_EXP = 1775
QUEST_37214 = 37214
HAEZEL_MANSION_NPC = 3007111

sm.completeQuest(QUEST_37214)
sm.giveExp(STORY_EXP)
sm.setQuestEx(QUEST_37214, "exp", "give")
sm.setSpeakerType(4)
sm.setSpeakerID(HAEZEL_MANSION_NPC)
sm.setParam(BOX_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(HAEZEL)
if not sm.sendAskYesNo("#face0#Oh, that reminds me... It wouldn't hurt to double-check your skills before you leave, Dominus."):
    sm.dispose()
sm.setSpeakerType(3)
sm.setSpeakerID(0)
sm.sendNext("#face0#Press the shortcut key #r(K)#k to open your Skill window.")
sm.sendSay("#face0#You can double-click on the skills in the window to use them and even click the ones you use often to register them to a Quick Slot.")
sm.sendSay("#face0#Without the magic your vassals took when they fled, you won't be able to use many of your skills. But once you get them back, you'll find Quick Slots very useful.")
sm.sendSay("#face0#You should be ready to depart, Dominus!")
