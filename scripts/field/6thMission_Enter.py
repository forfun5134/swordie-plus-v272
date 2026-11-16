# Erda Torrent : Somewhere Deep Within Sol Erda (993217790): the mission behind gate 6
from net.swordie.ms.client.character.hexa import SixthJobQuest as SJ

GATE_6_MISSION = 993217790
SYMBOL_GATE = 6
FLOOD_SCENE = 993217496
UNSTABLE_ERDAS = 9001065
ENIGMATIC_ERDAS = 9001066
UNSTABLE_ERDAS_2 = 9001070
ENIGMATIC_ERDAS_2 = 9001071
UNSTABLE_ERDAS_3 = 9001069
WAVES = (
    ((UNSTABLE_ERDAS, 21),),
    ((UNSTABLE_ERDAS, 7), (ENIGMATIC_ERDAS, 6), (UNSTABLE_ERDAS_2, 4), (ENIGMATIC_ERDAS_2, 4)),
    ((UNSTABLE_ERDAS, 7), (ENIGMATIC_ERDAS, 6), (UNSTABLE_ERDAS_2, 4), (ENIGMATIC_ERDAS_2, 4), (UNSTABLE_ERDAS_3, 1)),
)
MISSION_SECONDS = 300
GOAL = "Defeat all of the unstable Erdas."
FONT = 3
FONT_SIZE = 20
FONT_COLOUR = 15

if chr.getFieldID() != GATE_6_MISSION:
    sm.dispose()
field = chr.getField()
if SJ.regainBlocked(chr, SYMBOL_GATE) is not None:
    sm.warp(field.getInfo().getForcedReturn(), 0)
    sm.dispose()
sm.createClock(0, 0, MISSION_SECONDS)
sm.warpFieldLaterIfStillIn(MISSION_SECONDS * 1000, field.getInfo().getForcedReturn())
sm.progressMessageFont(FONT, FONT_SIZE, FONT_COLOUR, 0, GOAL)
sm.systemMessage(GOAL)
for wave in WAVES:
    ids = [mob for mob, count in wave]
    for mob, count in wave:
        for i in range(count):
            pos = field.getRandomPosOnWalkableFoothold(30, False)
            sm.spawnMob(mob, pos.getX(), pos.getY())
    for i in range(sum([count for mob, count in wave])):
        sm.waitForMobDeath(*ids)
sm.warp(FLOOD_SCENE, 0)
sm.dispose()
