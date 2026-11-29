# Chaos horntail gem
from net.swordie.ms.connection.packet import ReactorPool
from net.swordie.ms.connection.packet.field import FieldPacket
from net.swordie.ms.world.field.fieldeffect import FieldEffect

SUMMON_CHAOS_HORNTAIL = 8810130
SUMMON_X, SUMMON_Y = 92, 260
LAST_HIT = 6
TREMBLE_HIT = 5
HIT_ANIMATION = 200
LAST_HIT_ANIMATION = 1800
TREMBLE_MS = 1000
MESSAGE_DELAY = 2650
SUMMON_DELAY = 2700
APPEARS = "Horntail appears as the cave begins to echo."

reactor.incHitCount()
hits = reactor.getHitCount()
if hits <= LAST_HIT:
    reactor.increaseState()
    reactor.setOwnerID(chr.getId())
    delay = reactor.getHitDelay()
    animation = LAST_HIT_ANIMATION if hits == LAST_HIT else HIT_ANIMATION
    field.broadcastPacket(ReactorPool.reactorChangeState(reactor, delay, delay + animation))
if hits == 1:
    field.broadcastPacket(FieldPacket.fieldEffect(FieldEffect.changeBGM("Bgm14/HonTale", 0, 1)))
elif hits == TREMBLE_HIT:
    field.broadcastPacket(FieldPacket.fieldEffect(FieldEffect.tremble(TREMBLE_MS)))
elif hits == LAST_HIT:
    fieldSm = field.getScriptManager()
    fieldSm.invokeAfterDelay(MESSAGE_DELAY, "systemMessageToField", APPEARS)
    fieldSm.invokeAfterDelay(SUMMON_DELAY, "spawnMob", SUMMON_CHAOS_HORNTAIL, SUMMON_X, SUMMON_Y)
