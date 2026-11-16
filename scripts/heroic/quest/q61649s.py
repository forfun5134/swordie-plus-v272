# Reward and completion share the claim transaction.
from net.swordie.ms.client.character import BeginnerRewards

if not chr.getWorld().isReboot():
    execfile("scripts/quest/undefined.py")
else:
    sm.setSpeakerID(9010000)
    sm.sendNext("Potential gives equipment extra abilities. Use the magnifying glass in your inventory to reveal hidden Potential, and cubes to change it. You can practice with Curbrock's Shoulder Accessory.")
    sm.sendSayOkay(BeginnerRewards.message(sm.claimBeginnerReward(61649)))
    sm.dispose()
