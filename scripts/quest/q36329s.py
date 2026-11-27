# 36329 The Mysterious Voice Returns - after the Specter Battleground the player hears the voice again; accepting moves
# to the Explorer Job Advancement Map (field/enter_993166033.py), which brings the player back to this map
SELF_CLOSEABLE = 548
PLAYER = sm.getExplorerStorySpeaker()
QUEST_ALERT = 1099
EXPLORER_JOB_ADVANCEMENT_MAP = 993166033

sm.setSpeakerType(3)
sm.setParam(SELF_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(PLAYER)
sm.sendNext("#face0#(If I'd been stronger, I could have found Rondo's people...)")
sm.sendSay("#face0#(I thought I'd trained enough, but it looks like I still have a long way to go.)")
sm.sendSay("#face0#(And the flames of war engulfing Grandis... remind me of the disaster on Maple Island.)")
sm.sendSay("#face0#(There's so much pain in the world. More than I could have imagined.)")
sm.sendSay("#face0#(Is there anything I can do to help?)")
sm.sendSay("#face0#(I want to be strong enough to help everybody.)")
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
