# Waterfall Side Road (875004300): the Stump Spooks on the way up (65940 Trials on the Path)
execfile("scripts/quest/_moxuan_story.py")
STUMP_SPOOK = 9601666
TRIALS_ON_THE_PATH = 65940
CLIFF_PATH = 875004400
CLEAR_DELAY = 2500
MOBS = [(STUMP_SPOOK, x, y) for x, y in (
    (-280, 277), (-100, 305), (100, 308), (-580, -11), (-380, -11), (-215, 26), (-20, 26), (185, 26),
    (410, -35), (610, -35), (-575, -184), (-380, -184), (-515, -415), (-300, -415), (-80, -328), (100, -328))]
open_quest_map(TRIALS_ON_THE_PATH, MOBS,
               [(MO_XUAN, "#face0#There are too many monsters here for beginners to handle. I'll have to thin them out.")])
wait_until_cleared(len(MOBS))
sm.playSound(CLEAR_SOUND, 100)
sm.addPopUpSay(MO_XUAN, 2000, "#face1##bThat should be enough. Time to go further up.", "")
sm.sendDelay(CLEAR_DELAY)
sm.lockInGameUI(True, False)
sm.forcedFlip(True)
sm.sendDelay(300)
sm.forcedMove(True, 50)
sm.sendDelay(1000)
line(MO_XUAN, "#face0#I ran this path so many times when I was younger.", True)
sm.onLayer(1000, "00", 0, 0, 1, "Effect/DirectionWz2.img/MukhyunStory/7", 4, False, -1, False)
line(MO_XUAN, "#face1#Whoever was fastest would get all the snacks.")
line(MO_XUAN, "#face0#I was so naive, and Xiao Xiao was such a little tomboy.")
line(MO_XUAN, "#face0#If I only could go back...")
sm.sendDelay(4000)
sm.offLayer(1000, "00", False)
line(MO_XUAN, "#face4#Darn it. I promised Xiao Xiao I would look forward from now on...", True)
sm.blind(True, 255, 0, 0, 0, 600)
sm.sendDelay(900)
sm.lockInGameUI(False, True)
sm.warp(CLIFF_PATH)
sm.dispose()
