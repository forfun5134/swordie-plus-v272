# Xuanshan Mountain Vantage (875005000): the Stump Spooks on the school grounds (65926 Defeat Stump Spooks); clearing
# them goes to the scene
execfile("scripts/quest/_moxuan_story.py")
STUMP_SPOOK = 9601666
DEFEAT_STUMP_SPOOKS = 65926
VANTAGE_SCENE = 875003006
MOBS = [(STUMP_SPOOK, x, 101) for x in (-650, -500, -350, -200, -50, 100, 250, 400)]
MOBS += [(STUMP_SPOOK, x, -108) for x in (450, 600)]

if sm.hasQuest(DEFEAT_STUMP_SPOOKS):
    if sm.getQuestEx(DEFEAT_STUMP_SPOOKS, "chk") != "1":
        open_quest_map(DEFEAT_STUMP_SPOOKS, MOBS, [(MO_XUAN, "#face0#There really are Stump Spooks on our grounds...")])
        for kills in range(1, len(MOBS) + 1):
            sm.waitForMobDeath()
            sm.chatScript("Stump Spooks Defeated  %d/%d" % (kills, len(MOBS)))
        sm.setQuestEx(DEFEAT_STUMP_SPOOKS, "chk", "1")
    sm.warp(VANTAGE_SCENE)
sm.dispose()
