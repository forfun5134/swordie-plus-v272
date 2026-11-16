# Oni Forest : End of the Perilous Path (800021020)
CRAZED_ONI = 9400031
BERSERK_ONI = 9400032
SUSPICIOUS_ONI = 9400033
WAVES = (
    (2000, CRAZED_ONI, 14),
    (10900, BERSERK_ONI, 12),
    (10200, SUSPICIOUS_ONI, 14),
)
KILLS_NEEDED = 10
FIGHT_SECONDS = 1800
A_MEETING_WITH_KAMAITACHI = 58732
CLEAR_EFFECT = "monsterPark/clearF"
ONI_FOREST_END = 800021105

if not sm.hasQuest(A_MEETING_WITH_KAMAITACHI):
    sm.dispose()
field = chr.getField()
sm.createClock(0, 0, FIGHT_SECONDS)
ids = [mob for delay, mob, count in WAVES]
elapsed = 0
for delay, mob, count in WAVES:
    elapsed += delay
    for i in range(count):
        pos = field.getRandomPosOnWalkableFoothold(30, False)
        sm.spawnMobLaterIfStillIn(elapsed, mob, pos.getX(), pos.getY())
kills = {}
while len([mob for mob in ids if kills.get(mob, 0) >= KILLS_NEEDED]) < len(ids):
    mob = sm.waitForMobDeath(*ids).getTemplateId()
    kills[mob] = kills.get(mob, 0) + 1
sm.completeQuestNoCheck(A_MEETING_WITH_KAMAITACHI)
sm.showFieldEffect(CLEAR_EFFECT, 0)
sm.warpInstanceOut(ONI_FOREST_END, 0)
sm.dispose()
