# 65929 Beasts by the Riverside: the talk that ends it
execfile("scripts/quest/_moxuan_story.py")
line(XIAO_XIAO, "#face2#Well, it's a start, I guess?", True, param=BOX_CLOSEABLE)
line(MO_XUAN, "#face1#I would say so.", param=BOX_CLOSEABLE)
line(XIAO_XIAO, "#face4#Then let's move to the next spot. Meet me in Riverside 2!", param=BOX_CLOSEABLE)
sm.completeQuest(parentID)
sm.giveExp(883)
sm.giveExp(545)
sm.dispose()
