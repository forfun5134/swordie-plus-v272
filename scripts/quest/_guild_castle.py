# Guild Castle questline: the Energy Stone particles shared by its quest and field scripts (execfile).
from net.swordie.ms.connection.packet.field import ScenePacket

PARTICLE = "Effect/particle/GuildCastle_EnergyStone_1_%d"


def particles(on, spread=600):
    for i, key in enumerate(("01", "02", "03")):
        if on:
            sm.getChr().write(ScenePacket.keyedLayerOn(key, 0 if i == 2 else 100, 600, spread + 50 if i == 1 else spread, 0, PARTICLE % (i + 1)))
        else:
            sm.getChr().write(ScenePacket.keyedLayerOff(key, 1000))
