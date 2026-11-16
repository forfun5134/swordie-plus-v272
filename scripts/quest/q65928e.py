# 65928 Mission Briefing: the talk that ends it
execfile("scripts/quest/_moxuan_story.py")
line(XIAO_XIAO, "#face0#Look at all those little guys. There's so many!", True, param=BOX_CLOSEABLE)
line(MO_XUAN, "#face1#No kidding.", param=BOX_CLOSEABLE)
sm.completeQuest(parentID)
sm.giveExp(964)
sm.dispose()
