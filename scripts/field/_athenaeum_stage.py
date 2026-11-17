# Grand Athenaeum, Episode I hunting stages (Forest of Peace bat flocks, Stormy Forest trails): banner, clock, kills, clear
import math
import time
from net.swordie.ms.connection.packet import UserPacket

STAGE_SECONDS = 1200
CLOCK_END = "stageClockEnd"
FINAL_STAGE = 0
STAGES = {
    302030200: 1,
    302030300: 2,
    302030400: FINAL_STAGE,
    302050100: 1,
    302050200: 2,
    302050300: FINAL_STAGE,
}
STAGE_BANNER = "aswan/stageEff/stage"
STAGE_NUMBER = "aswan/stageEff/number/%d"
FINAL_BANNER = "aswan/stageEff/final"
CLEAR_EFFECT = "monsterPark/clear"
CLEAR_SOUND = "Party1/Clear"
SOUND_VOLUME = 100
RULE = "All monsters must be eliminated before you can move to the next stage."
STORM_FINAL_STAGE = 302050300
MASTER_OMEN = 8230012
MASTER_OMEN_X = 985
MASTER_OMEN_Y = 305
STAGE_VARIANTS = 100


def seconds_left():
    instance = chr.getInstance()
    if instance is None:
        return STAGE_SECONDS
    now = time.time()
    end = instance.getProperty(CLOCK_END)
    if end is None:
        end = now + STAGE_SECONDS
        instance.addProperty(CLOCK_END, end)
    return int(math.ceil(end - now))


# each stage has copies 01-04 (Map.wz onUserEnter of 302030201..302050304) that play as their 00 map
field_id = sm.getFieldID() - sm.getFieldID() % STAGE_VARIANTS
number = STAGES.get(field_id)
if number is not None:
    sm.createClock(seconds_left())
    if number == FINAL_STAGE:
        sm.showFieldEffect(FINAL_BANNER, 0)
    else:
        sm.showFieldEffect(STAGE_BANNER, 0)
        sm.showFieldEffect(STAGE_NUMBER % number, 0)
    chr.write(UserPacket.scriptProgressMessage(RULE))
    if field_id == STORM_FINAL_STAGE and chr.getField().getLifeByTemplateId(MASTER_OMEN) is None:
        sm.spawnMob(MASTER_OMEN, MASTER_OMEN_X, MASTER_OMEN_Y, False)
    while sm.hasMobsInField():
        sm.waitForMobDeath()
    sm.showFieldEffect(CLEAR_EFFECT, 0)
    sm.playSound(CLEAR_SOUND, SOUND_VOLUME)
sm.dispose()
