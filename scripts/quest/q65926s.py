# 65926 Defeat Stump Spooks: Mo Xuan goes down the mountain to clear them
execfile("scripts/quest/_moxuan_story.py")
XUANSHAN_MOUNTAIN_VANTAGE = 875005000
line(MO_XUAN, "#face3#(Yun Wu seems a little touchy. Did I do something to upset him?)", True)
line(MO_XUAN, "#face3#(Hmm. Maybe we can talk it out once I take care of the Stump Spooks.)")
if ask(MO_XUAN, "#face0#(Am I ready to head down?) \r\n\r\n#r(* If you accept, you'll travel to the quest map.)", param=BOX):
    sm.startQuest(parentID)
    sm.warp(XUANSHAN_MOUNTAIN_VANTAGE)
sm.dispose()
