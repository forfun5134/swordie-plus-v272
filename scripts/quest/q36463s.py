# 36463 Who Is Baroq? Part 2 - the "Mihile" in Tiru's Forest (Training Forest II)
TUTORIAL_RECORD = 36450
NEXT_MAP = 993166411
BOX_CLOSEABLE = 36
SELF_CLOSEABLE = 548
PLAYER = 1541178
MIHILE = 1541134

sm.setSpeakerType(3)
sm.setParam(BOX_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(MIHILE)
sm.playExclSoundWithDownBGM("Voice7.img/cygnus2022/14/1", 100)
sm.sendNext("#face0#Hmm? What are you doing here?")
sm.setParam(SELF_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(PLAYER)
sm.sendSay("#face0#Sir Mihile?")
sm.setParam(BOX_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(MIHILE)
sm.playExclSoundWithDownBGM("Voice7.img/cygnus2022/14/3", 100)
sm.sendSay("#face0#*ahem* Oh, it's you. Report in, soldier. State your purpose.")
sm.setParam(SELF_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(PLAYER)
sm.sendSay("#face0#Um, I'm here because of the intru...")
sm.sendSay("#face0##fc0xFFbfbfbf#(Wait. Something's off.)")
if sm.sendAskAccept2("#face0##fc0xFFbfbfbf#(Should I try to get to the bottom of this?)\r\n\r\n#b(* If you accept, you will go to talk alone with Mihile.)"):
    sm.setQuestEx(TUTORIAL_RECORD, "08", "m0")
    sm.startQuest(parentID)
    sm.warp(NEXT_MAP)
sm.dispose()
