# Hejin Outskirts (875004500): the way to Hejin (65944 Panic in Hejin)
execfile("scripts/quest/_moxuan_story.py")
SPOTTED_SHANBEAST = 9601667
BEGGAR_GUILD_GRUNT = 9601681
GRUNT_NPC = 9401298
PANIC_IN_HEJIN = 65944
MOBS = [(SPOTTED_SHANBEAST, x, 307) for x in (-650, -500, -350, -200, 100, -50, 250, 400, 650, 800)]
MOBS.append((BEGGAR_GUILD_GRUNT, -830, 307))
open_quest_map(PANIC_IN_HEJIN, MOBS, [(GRUNT_NPC, "Hero! Please, over here!")])
sm.dispose()
