# Reactor 2201004 (the Papulatus portal): the Piece of Cracked Dimension dropped on it in the Chaos clocktower fills
# the crack and the Time Sphere appears.
CHAOS_CLOCKTOWER = 220080300
TIME_SPHERE = 8500020
if field.getId() == CHAOS_CLOCKTOWER:
    for c in list(field.getChars()):
        csm = c.getScriptManager()
        csm.changeBGM("Bgm09/TimeAttack", 0, 0)
        csm.systemMessage("The Dimensional Crack was closed by the Dimensional Crack Fragment.")
    sm.spawnMob(TIME_SPHERE, -4, 179)
