# Chaos horntail gem
reactor.incHitCount()
if reactor.getHitCount() >= 5:
    sm.spawnMob(8810130, 95, 260)  # Summon Chaos Horntail: its revive data brings out the parts and the body, as in GMS
    sm.removeReactor()
