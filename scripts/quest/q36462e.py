# 36462 Who Is Baroq? Part 1 - end (Kiku, Training Forest I)
TUTORIAL_RECORD = 36450
BOX_CLOSEABLE = 36
SELF_CLOSEABLE = 548
PLAYER = 1541178
KIKU = 1541142

sm.setSpeakerType(3)
sm.setParam(BOX_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(KIKU)
sm.sendNext("#face0##h0#, it's you. Neinheart told me you'd be searching here.")
sm.sendSay("#face0#Don't worry, I have this area covered.")
sm.sendSay("#face0#Though apparently, there was a strange noise in Tiru's Forest a little while ago. Go search over there, if you would.")
sm.setParam(SELF_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(PLAYER)
sm.sendSay("#face0##fc0xFFbfbfbf#(Baroq wouldn't have any way of knowing that I was on a search mission.)")
sm.sendSay("#face0##fc0xFFbfbfbf#(This must be the real Kiku.)")
sm.sendSay("#face0#Got it. If I see anyone suspicious, I'll let you know.")
sm.completeQuest(parentID)
sm.setQuestEx(TUTORIAL_RECORD, "08", "m1")
sm.dispose()
