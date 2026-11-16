# Lethe story: [Lethe] Unto the Breach. Start
execfile("scripts/quest/_lethe_story.py")
HAEZEL_MANSION_NPC = 3007111
QUEST_37214 = 37214

sm.setSpeakerType(3)
sm.setParam(BOX_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(HAEZEL)
sm.sendNext("#face0#Here, Dominus! I took the liberty of preparing some supplies!")
sm.sendSay("#face0#I have potions here, quills, and materials for your dominium...")
sm.setSpeakerType(4)
sm.setSpeakerID(HAEZEL_MANSION_NPC)
if not sm.sendAskYesNo("#face0#Oh! Modern potions are quite different than the poultices you probably remember. They are much more convenient to use! Would you like me to show you?"):
    sm.dispose()
sm.setSpeakerType(3)
sm.setSpeakerID(0)
sm.sendNext("#face0#Press the shortcut key #r(I)#k to open your inventory.")
sm.sendSay("#face0#Then you can click potions in your Use tab and register them to the Quick Slot on the bottom right for convenient access.")
sm.setSpeakerType(4)
if not sm.sendAskYesNo("#face0#And...I also wished to give you a way to return to the mansion at will. It's a skill I developed during your long sleep."):
    sm.dispose()
sm.startQuest(QUEST_37214)
sm.setSpeakerType(3)
sm.sendNext("#face0#Good! Then when you're ready to learn the Return spell, just speak to me again!")
