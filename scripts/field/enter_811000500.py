# Hieizan Temple 5th Floor (811000500), first enter (v265 onFirstUserEnter): Princess No.
# In v265 the fight is on this floor; PrincessNoInstanceHelper counts the weekly clear when she falls.
# The shrine spirit npcs 9130110-9130114 are not in the v272 Npc.wz (and not placed in the v272 map), so they are not spawned.
if not sm.hasMobsInField():
    sm.spawnMob(9450022, -8, -205, False)
