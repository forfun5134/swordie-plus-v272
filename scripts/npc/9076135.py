# 3x Reward (9076135) | Ursus (Entry Map): Golden Time
from net.swordie.ms.world.field.instance.instancehelper.events import UrsusInstanceHelper as UH
if UH.isGoldenTime():
    sm.sendSayOkay("#bIt's Golden Time!#k Ursus pays triple Mesos. Golden Time: " + UH.goldenTimeDescription() + ".")
else:
    sm.sendSayOkay("Golden Time: " + UH.goldenTimeDescription() + ". Ursus pays triple Mesos.")
