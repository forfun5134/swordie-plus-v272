# Reward and completion share the claim transaction.
from net.swordie.ms.client.character import BeginnerRewards

if not chr.getWorld().isReboot():
    execfile("scripts/quest/undefined.py")
else:
    sm.setSpeakerID(9010000)
    sm.sendNext("Bonus Stats appear in green in an equipment item's description. Rebirth Flames can change the Bonus Stats on eligible equipment.")
    sm.sendSayOkay(BeginnerRewards.message(sm.claimBeginnerReward(61650)))
    sm.dispose()
