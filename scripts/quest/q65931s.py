# 65931 Beasts on Parade: Feng asks for Old Planks to mend the fence
execfile("scripts/quest/_moxuan_story.py")
line(FENG, "#face2#Y'know, those Stump Spooks are made of wood, the old kind that holds up well.", True, param=BOX_CLOSEABLE)
line(FENG, "#face1#How about it? Take out some Stump Spooks and rebuild the fence in one go. Sounds like a good deal to me.", param=BOX_CLOSEABLE)
line(XIAO_XIAO, "#face3#A very good deal! That's smart Mr. Feng!", param=BOX_CLOSEABLE)
line(FENG, "#face1#Haha. Oh, shucks, you. Anyway, you're going to need 10 Old Planks for the repairs. I hear #m875001106# is bustling with the buggers, so I'd start there.", param=BOX_CLOSEABLE)
line(XIAO_XIAO, "#face4#On it! Let's go, Brother!", param=BOX_CLOSEABLE)
sm.startQuest(parentID)
sm.dispose()
