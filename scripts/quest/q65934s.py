# 65934 More than a Feeling: back to the school through the Shanbeasts
execfile("scripts/quest/_moxuan_story.py")
XUANSHAN_CROSSROAD = 875004100
line(MO_XUAN, "#face0#Our detour put us behind schedule. We better hurry back before the others start getting worried.", True, param=BOX_CLOSEABLE)
line(XIAO_XIAO, "#face8#Say, you don't think the water at the school is tainted, do you?", param=BOX_CLOSEABLE)
line(MO_XUAN, "#face0#The source of that waterfall is within school grounds. Someone would have to snuck in, and nobody could sneak past Master and Yun Wu.", param=BOX_CLOSEABLE)
if ask(XIAO_XIAO, "#face1#Heehee. You're right. Okay, let's get moving!\r\n\r\n#r(* If you accept, you'll travel to the quest map.)"):
    sm.startQuest(parentID)
    sm.warp(XUANSHAN_CROSSROAD)
sm.dispose()
