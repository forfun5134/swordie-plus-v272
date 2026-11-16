# Cliff Path (875004400): the second climb (65940 Trials on the Path)
execfile("scripts/quest/_moxuan_story.py")
STUMP_SPOOK = 9601666
SPOTTED_SHANBEAST = 9601667
TRIALS_ON_THE_PATH = 65940
PATH_OF_TRIALS = 875003023
CLEAR_DELAY = 3900
MOBS = [(STUMP_SPOOK, x, y) for x, y in (
    (0, 271), (200, 271), (400, 271), (-610, 81), (-410, 81), (-220, 81), (-10, 81), (380, -35), (570, -35), (770, -35))]
MOBS += [(SPOTTED_SHANBEAST, x, y) for x, y in (
    (-550, -183), (-350, -183), (-150, -213), (50, -183), (250, -183), (-460, -394), (-270, -394))]
open_quest_map(TRIALS_ON_THE_PATH, MOBS, [(MO_XUAN, "#face0#At least everything is still accessible.")], True)
wait_until_cleared(len(MOBS))
sm.playSound(CLEAR_SOUND, 100)
sm.addPopUpSay(MO_XUAN, 2000, "#face1##bThings are settled here, too. Upwards again.", "")
sm.sendDelay(CLEAR_DELAY)
sm.warp(PATH_OF_TRIALS)
sm.dispose()
