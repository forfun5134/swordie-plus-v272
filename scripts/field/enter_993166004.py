# Hidden Street : Ereve Small Bridge 1 (993166004) - the player hears Olive is on the run, then finds her (36309);
# the quarrel ends in the timed fight on Small Bridge (993166050)
QUEST = 36309
BOWMAN_SCHOOL = 100000201
SMALL_BRIDGE = 993166050
BOX = 37
SELF = 549
OLIVE = 1541024
PLAYER = 1541034 if chr.getAvatarData().getAvatarLook().getGender() == 1 else 1541033
THOUGHT = "#face0##fc0xFFbfbfbf#"
EMOTION_OH = "Effect/OnUserEff.img/emotion/oh"
CHAT_BALLOON = "Effect/OnUserEff.img/normalEffect/demonSlayer/chatBalloon0"

if not sm.hasQuest(QUEST):
    sm.warp(BOWMAN_SCHOOL)
    sm.dispose()


def olive_says(text, voice):
    sm.setParam(BOX)
    sm.setInnerOverrideSpeakerTemplateID(OLIVE)
    sm.playExclSoundWithDownBGM("Voice6.img/adventure/7/%d" % voice, 100)
    sm.sendSay(text)


def player_says(text):
    sm.setParam(SELF)
    sm.setInnerOverrideSpeakerTemplateID(PLAYER)
    sm.sendSay(text)


sm.lockInGameUI(True, False)
sm.removeAdditionalEffect()
sm.forcedFlip(True)
sm.zoomCamera(0, 1500, 0, 1445, 77)
sm.blind(True, 255, 0, 0, 0, 0, 2)
sm.sendDelay(1200)
sm.blind(False, 0, 0, 0, 0, 1000)
sm.sendDelay(1400)
sm.forcedMove(True, 240)
sm.sendDelay(1650)
sm.setSpeakerType(3)
sm.setColor(1)
sm.setParam(SELF)
sm.setInnerOverrideSpeakerTemplateID(PLAYER)
sm.sendNext(THOUGHT + "(...She said the Bowman Instructional School was in charge of transporting the treasure, because it was so precious.)")
sm.forcedFlip(False)
sm.forcedMove(False, 190)
sm.sendDelay(1350)
sm.sendNext(THOUGHT + "(Which means the security must have been extra tight. So assuming Olive did steal the jewel... how, exactly?)")
sm.forcedMove(True, 50)
sm.sendDelay(450)
sm.sendNext(THOUGHT + "(Not only that... Apparently, there's already a ton of Explorers looking for her, but she's gone without a trace.)")
sm.forcedFlip(False)
sm.sendDelay(1000)
sm.showEffect(EMOTION_OH, 0, 0, 0, 0, 0, True, 0)
olive = sm.sendNpcController(OLIVE, 2345, 70)
sm.showNpcSpecialActionByObjectId(olive, "summon", 0)
sm.moveNpcByObjectId(olive, True, 340, 105)
sm.sendDelay(800)
sm.zoomCamera(500, 1500, 500, 2100, 30)
sm.sendDelay(800)
sm.setSayDelay(1500)
sm.sendNext("#face1#(Is that Olive?)")
sm.sendNext("#face0#Olive!")
sm.setSayDelay(0)
sm.showEffect(EMOTION_OH, 0, 5, -5, 0, olive, False, 0)
sm.sendDelay(1300)
sm.forcedMove(False, 420)
sm.showFadeTransition(1500, 0, 3000)
sm.zoomCamera(0, 1500, 0, 1970, 35)
sm.setNpcAlphaByObjectId(olive, 0, 0)
olive = sm.sendNpcController(OLIVE, 1966, -1)
sm.showNpcSpecialActionByObjectId(olive, "summon", 0)
sm.removeOverlapScreen(1500)
sm.sendDelay(3300)
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(OLIVE)
sm.playExclSoundWithDownBGM("Voice6.img/adventure/7/2", 100)
sm.sendNext("#face0##h0#? What are you doing here?")
player_says("#face0#What do you mean, 'What am I doing here'?! Do you not know what's going on? You're #rwanted#k. Everybody's saying you stole the treasure.")
olive_says("#face1#Oh, and let me guess, you believe them.", 4)
olive_says("#face1#I thought we were party members. Allies.", 5)
player_says("#face1#Hmm?")
player_says("#face1##fc0xFFbfbfbf#(Does she really think of me that way?)")
olive_says("#face1#I'm really disappointed, #h0#.", 7)
player_says("#face1#S-sorry.")
olive_says("#face2#Hmph! Whatever. I'm outta here.", 9)
player_says("#face0#...")
sm.moveNpcByObjectId(olive, False, 50, 100)
sm.sendDelay(1250)
sm.showEffect(CHAT_BALLOON, 0, 0, 18, 0, 0, True, 0)
sm.sendDelay(500)
sm.sendNext("#face0#Where do you think you're going?")
olive_says("#face1#Don't follow me. Or I'll make you regret it!", 11)
sm.blind(True, 255, 0, 0, 0, 500, 2)
sm.sendDelay(500)
sm.lockInGameUI(False, True)
sm.warpInstanceIn(SMALL_BRIDGE, 0)
sm.dispose()
