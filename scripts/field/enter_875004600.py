# Hejin Outskirts (875004600): the second stretch to Hejin (65944 Panic in Hejin)
execfile("scripts/quest/_moxuan_story.py")
SPOTTED_SHANBEAST = 9601667
WYVERN = 9601684
BEGGAR_GUILD_GRUNT = 9601681
FENG_MOB = 9601678
GRUNT_NPC = 9401299
PANIC_IN_HEJIN = 65944
MOBS = [(SPOTTED_SHANBEAST, x, 307) for x in (-650, -500, -350, -200, -50, 100, 250)]
MOBS += [(WYVERN, 400, 307), (WYVERN, 550, 307), (SPOTTED_SHANBEAST, 700, 307), (SPOTTED_SHANBEAST, 850, 307),
         (BEGGAR_GUILD_GRUNT, -900, 307), (FENG_MOB, -800, 307)]
open_quest_map(PANIC_IN_HEJIN, MOBS,
               [(GRUNT_NPC, "#face0#It's Mo Xuan!"), (FENG, "#face0#And in the nick of time, too!")], True)
sm.dispose()
