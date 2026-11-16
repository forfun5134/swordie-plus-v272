# 65943 Overcoming One's Own Limits: Mo Xuan sets out for the Drill Hall
execfile("scripts/quest/_moxuan_story.py")
MO_XUAN = 9401275
XIAO_XIAO = 9401277
DRILL_HALL = 875003029
line(MO_XUAN, "#face4#(Overcoming one's own limits...) ", True, param=BOX_CLOSEABLE)
line(MO_XUAN, "#face0#Hey... Xiao Xiao.", param=BOX_CLOSEABLE)
line(XIAO_XIAO, "#face1#You don't even have to ask, Brother. I can handle the students, so go do whatever you need to do.", param=BOX_CLOSEABLE)
line(MO_XUAN, "#face1#Thanks.", param=BOX_CLOSEABLE)
if ask(MO_XUAN, "#face4#I'll be going, then."):
    sm.warp(DRILL_HALL)
sm.dispose()
