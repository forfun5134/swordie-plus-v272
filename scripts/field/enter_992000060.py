# Ancient Maple World : World Below Earth (992000060): the Tower under the Sea story, scene 6
TOWER_OF_OZ_TOWER_UNDER_THE_SEA = 42009
ILLUSTRATION = 992000070

if not sm.hasQuest(TOWER_OF_OZ_TOWER_UNDER_THE_SEA):
    sm.dispose()

sm.lockInGameUI(True, True)
sm.hideUser(True)
sm.sendDelay(3000)
sm.moveCamera(False, 900, -132, 536)
sm.blind(True, 200, 0, 0, 0, 800)
sm.sendDelay(1000)
sm.sayMonologue("I wasn't counting on that. Because it means...", 0)
sm.playExclSoundWithDownBGM("Voice.img/aquaris/Alicia_Soul/Scene6/0", 100)
sm.sayMonologue("All the creatures here in my tower... They have nowhere to go.", 0)
sm.playExclSoundWithDownBGM("Voice.img/aquaris/Alicia_Soul/Scene6/1", 100)
sm.sayMonologue("Worse, my powers just haven't been enough to keep the Black Mage's corruption out.", 1)
sm.playExclSoundWithDownBGM("Voice.img/aquaris/Alicia_Soul/Scene6/2", 100)
sm.sendDelay(1000)
sm.lockInGameUI(False, True)
sm.warp(ILLUSTRATION)
sm.dispose()
