# Jawad (9070102) | Ursus (Entry Map)
from net.swordie.ms.world.field.instance.instancehelper.pq import PartyQuestRecords as PR
from net.swordie.ms.client.character import UrsusRewards
sm.setSpeakerID(9070102)
if UrsusRewards.handles(chr):
    if sm.sendAskYesNo("You have defeated Ursus #b" + str(PR.getClears(chr, "ursus")) +
                      "#k time(s). Rewards that could not fit are saved for you. Collect your oldest pending reward?"):
        sm.sendSayOkay(UrsusRewards.message(UrsusRewards.claimPending(chr)))
else:
    sm.sendSayOkay("I am Jawad, Masarayu's faithful agent. You have defeated Ursus #b" + str(PR.getClears(chr, "ursus")) +
                   "#k time(s). Masarayu pays you in Mesos the moment Ursus falls.")
