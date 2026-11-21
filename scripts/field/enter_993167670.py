# Tyrant's Throne (993167670), own copy: [Heliseum] The Final Battle (38858) against the story Magnus
import time

MAGNUS = 9834324
QUEST = 38858
ESCAPE_THRONE = 993167509
MAGNUS_X = 1763
MAGNUS_Y = -1347
CLEAR_EFFECT = "monsterPark/clear"
CLEAR_SOUND = "Party1/Clear"
SOUND_VOLUME = 100
ESCAPE_DELAY = 2

if chr.getInstance() is not None and sm.hasQuest(QUEST) and not sm.isComplete(QUEST) and not sm.hasMobsInField():
    sm.spawnMob(MAGNUS, MAGNUS_X, MAGNUS_Y, False)
    sm.chatScript("Defeat Magnus!")
    sm.waitForMobDeath(MAGNUS)
    sm.showFieldEffect(CLEAR_EFFECT, 0)
    sm.playSound(CLEAR_SOUND, SOUND_VOLUME)
    time.sleep(ESCAPE_DELAY)
    sm.warpInstanceIn(ESCAPE_THRONE, 0)
sm.dispose()
