# 65924 Xuan vs. Xiao: Xiao Xiao asks for a match in the drill hall
execfile("scripts/quest/_moxuan_story.py")
XUANSHAN_SCHOOL_DRILL_HALL = 875004000
line(XIAO_XIAO, "#face3#I'm ready!", True, param=BOX_CLOSEABLE)
line(MO_XUAN, "#face1#Eager as always. ", param=BOX_CLOSEABLE)
if ask(XIAO_XIAO, "#face4#Don't go easy one me, Brother!\r\n\r\n#r(* If you accept, you'll travel to the quest map.)", param=BOX):
    sm.startQuest(parentID)
    sm.warp(XUANSHAN_SCHOOL_DRILL_HALL)
sm.dispose()
