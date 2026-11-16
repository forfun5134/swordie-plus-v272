# Oni Forest : Oni Forest Entrance (800021000)
import time

CRAZED_ONI = 9400031
BERSERK_ONI = 9400032
SUSPICIOUS_ONI = 9400033
GIANT_CRAZED_ONI = 9400053
WAVES = (
    (CRAZED_ONI, 15),
    (BERSERK_ONI, 15),
    (SUSPICIOUS_ONI, 15),
    (GIANT_CRAZED_ONI, 1),
)
FIGHT_SECONDS = 130
FIRST_WAVE_DELAY = 5100
WAVE_INTERVAL = 31100
DAIDARABOTCHI_S_SECOND_MESSAGE = 58730
SECOND_MESSAGE_FOUGHT = "3"
DUMMY = 61488
CLEAR_EXP = 5377700
CLEAR_EFFECT = "monsterPark/clearF"
CLEAR_DELAY = 4400
BEGINNING_OF_THE_PERILOUS_PATH = 800021102

if not sm.hasQuestCompleted(DAIDARABOTCHI_S_SECOND_MESSAGE) or sm.hasQuestCompleted(DUMMY):
    sm.dispose()
field = chr.getField()
sm.createClock(0, 0, FIGHT_SECONDS)
delay = FIRST_WAVE_DELAY
total = 0
for mob, count in WAVES:
    for i in range(count):
        pos = field.getRandomPosOnWalkableFoothold(30, False)
        sm.spawnMobLaterIfStillIn(delay, mob, pos.getX(), pos.getY())
    delay += WAVE_INTERVAL
    total += count
ids = [mob for mob, count in WAVES]
for i in range(total):
    sm.waitForMobDeath(*ids)
sm.showFieldEffect(CLEAR_EFFECT, 0)
time.sleep(CLEAR_DELAY / 1000.0)
sm.completeQuestNoCheck(DUMMY)
sm.showClearStageExpWindow(CLEAR_EXP)
sm.setQuestEx(DAIDARABOTCHI_S_SECOND_MESSAGE, "state", SECOND_MESSAGE_FOUGHT)
sm.warpInstanceOut(BEGINNING_OF_THE_PERILOUS_PATH, 0)
sm.dispose()
