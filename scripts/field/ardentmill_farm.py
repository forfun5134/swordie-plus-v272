# Saffron's Herb Field (910001001) and Cole's Mine (910001002), shared by ardentmill_herb_field / ardentmill_mine.
# Map.wz places no herbs or veins in these two fields, but the lectures say to gather there: "Obtain 1 Clary Sage by
# harvesting Silver Herb in Saffron's Herb Field" (3195) and "... Faded Silver Ore by harvesting Silver Vein in Cole's
# Mine" (3197). Reactor.wz has a second, unplaced, level 1 Silver Herb (100010) and Silver Vein (200010); they're put
# on the fields' platforms here, the way the Novice Secret Herb Patch / Mine (910001003 / 910001005) place theirs
# (2 above a foothold). Gathered ones come back the next time someone enters. Their drops: GameConstants gatherDrops.
FARMS = {
    910001001: (100010, [(390, 508), (900, 508), (1400, 508), (330, 208), (1030, 268), (950, -32)]),
    910001002: (200010, [(390, 508), (900, 508), (1400, 508), (580, 208), (900, 268), (1030, -32)]),
}

farm = FARMS.get(sm.getFieldID())
if farm is not None:
    reactor_id, spots = farm
    have = [r.getPosition().getX() for r in field.getReactors() if r.getTemplateId() == reactor_id]
    for x, y in spots:
        if x not in have:
            sm.spawnReactor(reactor_id, x, y)
sm.dispose()
