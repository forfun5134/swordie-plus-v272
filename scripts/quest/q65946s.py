# 65946 Back Alley Shadows: the grunt brings news of the fire
execfile("scripts/quest/_moxuan_story.py")
BEGGAR_GUILD_GRUNT = 9401299
ABANDONED_WAREHOUSE = 875004700
line(BEGGAR_GUILD_GRUNT, "#face0#Mo Xuan!", True, param=BOX_CLOSEABLE)
line(BEGGAR_GUILD_GRUNT, "#face0#Those outsiders in black are here, too! And they set the warehouse on fire!", param=BOX_CLOSEABLE)
if ask(BEGGAR_GUILD_GRUNT, "#face0#Straight ahead! Hurry!\r\n\r\n#r(* If you accept, you'll travel to the quest map.)"):
    sm.startQuest(parentID)
    sm.warp(ABANDONED_WAREHOUSE)
sm.dispose()
