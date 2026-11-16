# Stump Town (867111000) - A Mysterious Past scene, Tutu playing in the village
execfile("scripts/quest/_stellar.py")

RESIDENT_GIRL = 9400047
RESIDENT_BOY = 9400048
TUTU = 9400036
SPACE_PIRATE_COMMANDER = 9400039
SPACE_PIRATE = 9400041
NEXT_SCENE_MAP = 867111001
EMOTION_LOVE = "Effect/OnUserEff.img/emotion/love"
EXCLAMATION_BALLOON = "Effect/OnUserEff/emotionBalloon/exclamation3"
FROG_CRY = "PL_3min.img/direction/frog_cry"
FROG_SHOUT = "PL_3min.img/direction/frog_shout"
THUNDER_ONE = "SoundEff.img/thunder2"
THUNDER_TWO = "SoundEff.img/thunder3"
VILLAGE_BGM = "Bgm05/WolfWood"
SILENT_BGM = "Bgm00/Silence"
TITLE_EFFECT = "#fs18#1 Hour Before Tutu's Disappearance"
ABDUCTION_ZOOM = 1500


def fadeOutAndIn(fadeOutMs):
    sm.blind(True, 255, 0, 0, 0, fadeOutMs)
    sm.sendDelay(fadeOutMs)
    sm.sendDelay(SCENE_BEAT_MS)


def fadeIn():
    sm.blind(True, 255, 0, 0, 0, 0)
    sm.sendDelay(SCENE_BEAT_MS)
    sm.blind(False, 0, 0, 0, 0, SCENE_FADE_IN_MS)
    sm.sendDelay(1400)


sm.lockInGameUI(True, False)
sm.hideUser(True)
girl = sm.sendNpcController(RESIDENT_GIRL, 552, 708)
sm.showNpcSpecialActionByObjectId(girl, "summon", 0)
boy = sm.sendNpcController(RESIDENT_BOY, 356, 708)
sm.showNpcSpecialActionByObjectId(boy, "summon", 0)
tutu = sm.sendNpcController(TUTU, 940, 708)
sm.showNpcSpecialActionByObjectId(tutu, "summon", 0)
sm.sendDelay(4200)
sm.createFieldTextEffect(TITLE_EFFECT, 100, 2200, 6, -50, -50, 1, 4, 0, 0, 0)
sm.showEffect(EMOTION_LOVE, 0, 0, 0, 0, girl, True, 0)
sm.sendDelay(SCENE_PAUSE_MS)
sm.showEffect(EMOTION_LOVE, 0, 0, 0, 0, tutu, True, 0)
sm.sendDelay(SCENE_PAUSE_MS)
sm.playExclSoundWithDownBGM(FROG_CRY, 100)
scene(RESIDENT_GIRL, "Hahaha. You're the best, Tutu! Thanks for playing with me today. I had fun!", True)
sm.playExclSoundWithDownBGM(FROG_CRY, 100)
scene(RESIDENT_BOY, "Goodnight Tutu! See you tomorrow.")
sm.sendDelay(SCENE_BEAT_MS)
sm.flipNpcByObjectId(girl, True)
sm.sendDelay(SCENE_FADE_MS)
sm.flipNpcByObjectId(boy, True)
fadeOutAndIn(SCENE_FADE_MS)
sm.playExclSoundWithDownBGM(THUNDER_ONE, 100)
scene(TUTU, "Crooooak!", True)
sm.playExclSoundWithDownBGM(FROG_SHOUT, 100)
sm.sendDelay(SCENE_FADE_MS)
sm.sendNpcController(tutu, False)
sm.sendDelay(SCENE_FADE_MS)
fadeIn()
sm.sendDelay(SCENE_FADE_MS)
sm.sendDelay(1000)
sm.playExclSoundWithDownBGM(THUNDER_TWO, 100)
sm.changeBGM(VILLAGE_BGM, 0, 0)
sm.flipNpcByObjectId(girl, False)
scene(RESIDENT_GIRL, "What was that sound?", True)
sm.flipNpcByObjectId(boy, False)
scene(RESIDENT_BOY, "That was Tutu's voice!")
sm.sendDelay(SCENE_BEAT_MS)
commander = sm.sendNpcController(SPACE_PIRATE_COMMANDER, 2257, 375)
sm.showNpcSpecialActionByObjectId(commander, "summon", 0)
pirate = sm.sendNpcController(SPACE_PIRATE, 2523, 375)
sm.showNpcSpecialActionByObjectId(pirate, "summon", 0)
captive = sm.sendNpcController(TUTU, 2381, 375)
sm.showNpcSpecialActionByObjectId(captive, "summon", 0)
sm.sendDelay(SCENE_FADE_MS)
sm.moveCamera(False, 300, 2000, 300)
sm.sendDelay(4469)
sm.sendDelay(SCENE_BEAT_MS)
sm.blind(True, 255, 0, 0, 0, SCENE_FADE_MS)
sm.sendDelay(SCENE_FADE_MS)
sm.zoomCamera(200, ABDUCTION_ZOOM, 500, 2200, 300)
fadeIn()
sm.showEffect(EXCLAMATION_BALLOON, 0, 0, 0, 0, captive, True, 0)
sm.sendDelay(2000)
sm.flipNpcByObjectId(commander, False)
sm.sendDelay(SCENE_BEAT_MS)
sm.sendNpcController(commander, False)
sm.sendNpcController(pirate, False)
sm.sendNpcController(captive, False)
sm.sendDelay(SCENE_BEAT_MS)
sm.zoomCamera(0, 1000, 0, 2147483647, 2147483647)
sm.moveCameraBack(0)
scene(RESIDENT_BOY, "Oh no! I've got to warn the village!", True)
sm.changeBGM(SILENT_BGM, 0, 0)
sm.sendDelay(SCENE_BEAT_MS)
sm.blind(True, 255, 0, 0, 0, 250)
sm.sendDelay(250)
sm.hideUser(False)
sm.lockInGameUI(False, True)
sm.warp(NEXT_SCENE_MAP)
sm.dispose()
