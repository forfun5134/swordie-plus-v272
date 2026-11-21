# Shared by the Mo Xuan story's three fights. Each quest asks you to defeat a monster that no map places: the including
# script sets BOSS_QUEST, and this sends you into your own copy of the fight's map with the monster standing where its
# NPC stands (Map.wz life).
#   65981 Knowledge is Power: Yun Wu (9601661) in the Small Temple
#   65985 Servant of the Devil Clan: Yun Wu (9601662) in the Temple of the Devil Clan
#   65986 Fiendish Matron: Fiendish Matron (9601663) in the Temple of the Devil Clan
FIGHTS = {
    65981: (875000108, 1, 9601661, 127, 420),
    65985: (875002001, 0, 9601662, 39, 82),
    65986: (875002001, 0, 9601663, 320, 77),
}

fight = FIGHTS.get(BOSS_QUEST)
if fight is not None:
    fieldId, portal, mob, x, y = fight
    sm.warpInstanceIn(fieldId, portal)
    sm.spawnMob(mob, x, y, False)
