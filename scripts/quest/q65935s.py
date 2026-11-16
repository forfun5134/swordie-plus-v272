# 65935 Scenes Unknown: the last stretch to the school
execfile("scripts/quest/_moxuan_story.py")
XUANSHAN_SCHOOL_RUINS = 875003016
line(XIAO_XIAO, "#face8#Just a little further!", True, param=BOX_CLOSEABLE)
line(MO_XUAN, "#face3#Right... let's go.", param=BOX_CLOSEABLE)
if ask(XIAO_XIAO, "#face8#Are you sure you can start moving right away?"):
    sm.startQuest(parentID)
    sm.warp(XUANSHAN_SCHOOL_RUINS)
sm.dispose()
