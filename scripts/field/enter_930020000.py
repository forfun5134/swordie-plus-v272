# Fairy Forest Center. The client has the route and footholds, but no static mob placements.
VESTIGE = 9300531
SPAWNS = ((-398, 145), (-550, -320), (198, -320), (630, -123), (751, 145))

if sm.hasQuest(25649) and sm.hasInstanceProperty("guwaruEncounter"):
    if not sm.hasInstanceProperty("guwaruVestigesSpawned"):
        for x, y in SPAWNS:
            sm.spawnMob(VESTIGE, x, y, False)
        chr.getInstance().addProperty("guwaruVestigesSpawned", True)
