# 993060067: monsters for the story fight of 35628
if sm.hasQuest(35628) and not sm.hasMobsInField():
    sm.spawnMob(8644636, -4200, -488, False)
    sm.spawnMob(8644637, -3800, -488, False)
    # no Barbed Glare (8644608): players can't damage it (Mob.wz damagedByMob), so the map would never clear
    sm.spawnMob(8644636, -2600, -488, False)
    sm.spawnMob(8644637, -2200, -488, False)
