# 65939 What to Do Next: Xiao Xiao's resolve, the Clinic scene follows
execfile("scripts/quest/_moxuan_story.py")
CLINIC = 875003021
XIAO_XIAO = 9401277
MO_XUAN = 9401275
line(XIAO_XIAO, "#face6#Th-that's horrible...", True, param=BOX_CLOSEABLE)
line(XIAO_XIAO, "#face6#*sniffle* We have to find the perpetrator!", param=BOX_CLOSEABLE)
line(MO_XUAN, "#face4#We will.", param=BOX_CLOSEABLE)
sm.warp(CLINIC)
sm.dispose()
