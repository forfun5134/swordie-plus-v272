# 65930 Rampaging Beasts by the Riverside 2: the Grumpy Moshas of Riverside 2
execfile("scripts/quest/_moxuan_story.py")
line(XIAO_XIAO, "#face0#There are tons of Moshas, too.", True, param=BOX_CLOSEABLE)
line(XIAO_XIAO, "#face0#Boy am I glad you decided to tag along, Brother. This would have taken me all day.", param=BOX_CLOSEABLE)
if ask(XIAO_XIAO, "#face3#Same deal as before. 20 Grumpy Moshas each, okay?"):
    sm.startQuest(parentID)
sm.dispose()
