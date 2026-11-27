# 36333 Resonance of the Mysterious Voice - after Tess's story the voice calls again; accepting moves to the
# Explorer Job Advancement Map (field/enter_993166033.py), which brings the player back here
SELF_CLOSEABLE = 548
PLAYER = sm.getExplorerStorySpeaker()
QUEST_ALERT = 1099
EXPLORER_JOB_ADVANCEMENT_MAP = 993166033

sm.setSpeakerType(3)
sm.setParam(SELF_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(PLAYER)
sm.sendNext("#face0#(I didn't know Tess had that kind of past. As close as we were, I had no idea...)")
sm.sendSay("#face0#(Tess must have desperate all this time.)")
sm.sendSay("#face0#(Every day... dwelling on the curse written in his family's blood...)")
sm.sendSay("#face0#(Rondo, Tess... Can I do anything for my friends? Can I ever really stand up to the Black Mage?)")
sm.sendSay("#face0#(Sugar would want me to keep going.)")
sm.sendSay("#face0#(And if I see the Black Mage again, I'll have to be as strong as I can be.)")
sm.lockInGameUI(True, False)
sm.blind(True, 255, 0, 0, 0, 0)
sm.blind(True, 255, 0, 0, 0, 0, 2)
sm.sendDelay(1200)
sm.blind(False, 0, 0, 0, 0, 1000)
sm.sendDelay(1400)
sm.sendDelay(500)
sm.sendDelay(2000)
sm.speechBalloonForUser(True, 0, 1, "......!", 2000, 1, 0, 0, 0, 4, 0)
sm.sendDelay(2000)
sm.speechBalloonForUser(True, 0, 1, "There it is again. The voice in my head.", 2000, 1, 0, 0, 0, 4, 0)
if not sm.sendAskYesNo("#face0##fc0xFFbfbfbf#(Let me concentrate on the voice...)"):
    sm.lockInGameUI(False, True)
    sm.dispose()
sm.setQuestEx(QUEST_ALERT, "qid", str(parentID))
sm.startQuest(parentID)
sm.setQRValue(parentID, "rMap", str(sm.getFieldID()))
sm.lockInGameUI(False, True)
sm.warp(EXPLORER_JOB_ADVANCEMENT_MAP)
sm.dispose()
