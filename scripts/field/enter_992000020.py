# Ancient Maple World : Jungle (992000020): the Tower under the Sea story, scene 1
TOWER_OF_OZ_TOWER_UNDER_THE_SEA = 42009
ILLUSTRATION = 992000030

if not sm.hasQuest(TOWER_OF_OZ_TOWER_UNDER_THE_SEA):
    sm.dispose()

sm.lockInGameUI(True, True)
sm.hideUser(True)
sm.moveCamera(False, 0, -900, 265)
sm.sendDelay(1500)
sm.moveCamera(False, 900, 834, 265)
sm.blind(True, 200, 0, 0, 0, 800)
sm.sendDelay(1000)
sm.sayMonologue("Back then, Maple World was full of beautiful, brainless creatures...", 0)
sm.playExclSoundWithDownBGM("Voice.img/aquaris/Alicia_Soul/Scene1/0", 100)
sm.sayMonologue("...Then the Black Mage's darkness started warping all these creatures, giving them intelligence...and selfishness.", 1)
sm.playExclSoundWithDownBGM("Voice.img/aquaris/Alicia_Soul/Scene1/1", 100)
sm.sendDelay(2000)
sm.lockInGameUI(False, True)
sm.warp(ILLUSTRATION)
sm.dispose()
