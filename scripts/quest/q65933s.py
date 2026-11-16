# 65933 Collapsed Lindaer: Mosha Feathers and a water sample
execfile("scripts/quest/_moxuan_story.py")
line(XIAO_XIAO, "#face3#Let's split up, Brother. ", True, param=BOX_CLOSEABLE)
line(XIAO_XIAO, "#face3#I'll go get the water, while you collect the Mosha Feathers. Grab 10 just to be safe.", param=BOX_CLOSEABLE)
line(MO_XUAN, "#face0#Okay.", param=BOX_CLOSEABLE)
line(XIAO_XIAO, "#face4#Race you back!", param=BOX_CLOSEABLE)
sm.startQuest(parentID)
sm.dispose()
