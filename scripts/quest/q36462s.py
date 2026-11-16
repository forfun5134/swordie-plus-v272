# 36462 Who Is Baroq? Part 1 - starts by itself in Ereve (Crossroads of Ereve)
SELF_CLOSEABLE = 548
PLAYER = 1541178

sm.setSpeakerType(3)
sm.setParam(SELF_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(PLAYER)
sm.sendNext("#face0#Where are you, Baroq? I bet you haven't gone far...")
sm.sendSay("#face0#No time for this. Let's start the search.")
sm.sendSay("#face0##fc0xFFbfbfbf#(Start the search from the Training Forest I.)\r\n\r\n#r(* You'll gain your 1st Job Advancement after completing the quest.)")
sm.startQuest(parentID)
sm.dispose()
