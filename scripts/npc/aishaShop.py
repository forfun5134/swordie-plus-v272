# Aisha (9070101) | Ursus (Entry Map)
from net.swordie.ms.client.character import UrsusRewards
sm.setSpeakerID(9070101)
message = "I'm Aisha, Masarayu's financial advisor. Masarayu pays for Ursus in Mesos, so there's nothing for me to exchange right now."
if UrsusRewards.handles(chr):
    message += " If a reward could not fit, make room and speak to Jawad to collect it."
sm.sendSayOkay(message)
