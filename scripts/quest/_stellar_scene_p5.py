# Helpers of the fight chapters' scene maps (867111033 to 867111035, the ship's tube room), loaded with execfile after
# _stellar.py by the three enter scripts. The maps are Kobold cave look-alikes (the story set's ISS Pillager rooms,
# 867111030 to 867111032, are not used yet). The bottom floor (y 305) lies below the camera's limit (VRBottom 295), so
# anything there is off screen; everything stands on the platform at y 126, which runs from x 381 to 1820.
GROUND_Y = 126
HERO_X = 580


def partyActors():
    """The detectives standing in the tube room; the last of the list is Chase, where the player stood."""
    sm.teleportInField(HERO_X, GROUND_Y)
    zen = actor(ZEN, 420, GROUND_Y)
    kanna = actor(KANNA, 465, GROUND_Y)
    haku = actor(HAKU, 505, GROUND_Y)
    hayato = actor(HAYATO, 540, GROUND_Y)
    jett = actor(JETT, 640, GROUND_Y)
    hero = actor(CHASE, HERO_X, GROUND_Y)
    return [zen, kanna, haku, hayato, jett, hero]


def endScene(actors):
    """Gives the player back (visible, free to move) and removes the scene actors, staying on the map for a fight."""
    sm.hideUser(False)
    sm.lockInGameUI(False, True)
    for obj in actors:
        sm.sendNpcController(obj, False)


def fight(mobIds, spawns):
    """Spawns each (mob, x) on the ground and waits until none of mobIds is left on the map: after each death it looks
    at the map again rather than counting deaths. Never sm.sendDelay here: it waits for the client's in-game direction
    answer, which never comes outside a scene, and froze the Alpha Tutu fight after the kill."""
    for mob, x in spawns:
        sm.spawnMob(mob, x, GROUND_Y, False)
    while any(sm.hasMobById(m) for m in mobIds):
        sm.waitForMobDeath()


def completeQuiet(questId):
    """Completes a quest and records the case step without the stage clear window (a fight's end)."""
    sm.completeQuestNoCheck(questId)
    sm.setQuestEx(CASE_PROGRESS, str(questId - 59699), "1")


def leaveMap():
    sm.warp(returnMapOf(LEAFRE_FOREST_MAP))
    sm.dispose()
