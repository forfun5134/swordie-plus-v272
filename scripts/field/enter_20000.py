# Maple Road : Snail Park (20000) - after the flashback, Sugar asks the player to go on the adventure with her (36304)
PARENT_QUEST = 36304
BOX = 37
BOX_CLOSEABLE = 36
SELF_CLOSEABLE = 548
SUGAR = 1541022
PLAYER = 1541034 if chr.getAvatarData().getAvatarLook().getGender() == 1 else 1541033

if sm.getQuestEx(PARENT_QUEST, "state") == "1" and not sm.hasQuest(PARENT_QUEST):
    sm.lockInGameUI(True, False)
    sm.removeAdditionalEffect()
    sm.blind(True, 255, 0, 0, 0, 0)
    sm.forcedFlip(False)
    sm.zoomCamera(0, 1500, 0, 250, 20)
    sm.blind(False, 0, 0, 0, 0, 800)
    sm.sendDelay(1500)
    sm.setSpeakerType(3)
    sm.setParam(BOX_CLOSEABLE)
    sm.setColor(1)
    sm.setInnerOverrideSpeakerTemplateID(SUGAR)
    sm.playExclSoundWithDownBGM("Voice6.img/adventure/3/33", 100)
    sm.sendNext("#face0#Well, listen. Um... If you do go on an adventure, you'll have a lot of hard times, but a lot of good times too.")
    sm.playExclSoundWithDownBGM("Voice6.img/adventure/3/34", 100)
    sm.sendSay("#face1#And, uh, having somebody there with you makes the hard times go a lot easier. So, uh... #h0#, how would you feel about having an adventure with me?")
    sm.setParam(SELF_CLOSEABLE)
    sm.setInnerOverrideSpeakerTemplateID(PLAYER)
    sm.sendSay("#face0##fc0xFFbfbfbf#(Maybe that glowing maple leaf was a sign?)")
    if sm.sendAskAccept2("#face0##fc0xFFbfbfbf#(I might find out, if I go with her. Should I?)"):
        sm.setParam(BOX)
        sm.setInnerOverrideSpeakerTemplateID(SUGAR)
        sm.playExclSoundWithDownBGM("Voice6.img/adventure/3/35", 100)
        sm.sendNext("#face2#Really? You're not just saying that, are you? *happy sigh*")
        sm.playExclSoundWithDownBGM("Voice6.img/adventure/3/36", 100)
        sm.sendSay("#face2#All right, let's get our tickets!")
        sm.showFadeTransition(1000, 0, 3000)
        sm.zoomCamera(0, 1000, 0, 2147483647, 2147483647)
        sm.resetCamera()
        sm.sendDelay(300)
        sm.removeOverlapScreen(1000)
        sm.lockInGameUI(False, True)
        sm.setQuestEx(PARENT_QUEST, "state", "0")
        sm.startQuest(PARENT_QUEST)
    else:
        sm.setQuestEx(PARENT_QUEST, "state", "0")
        sm.lockInGameUI(False, True)
else:
    sm.showEffect("maplemap/enter/20000", 0)
sm.dispose()
