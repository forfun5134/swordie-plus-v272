# Abandoned Warehouse (875004700): the way to the fire (65946 Back Alley Shadows)
execfile("scripts/quest/_moxuan_story.py")
SPOTTED_SHANBEAST = 9601667
WYVERN = 9601684
BEGGAR_GUILD_GRUNT = 9601681
GRUNT_NPC = 9401299
BACK_ALLEY_SHADOWS = 65946
MOBS = [(SPOTTED_SHANBEAST, -400, 307), (SPOTTED_SHANBEAST, -250, 307), (WYVERN, -100, 307), (WYVERN, 50, 307),
        (BEGGAR_GUILD_GRUNT, 150, 307)]
open_quest_map(BACK_ALLEY_SHADOWS, MOBS, [(GRUNT_NPC, "#face0#Hero, over here!")])
sm.dispose()
