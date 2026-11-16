# v271 level33 pet tutorial. Reward and quest completion share one durable claim.
from net.swordie.ms.client.character import BeginnerRewards

if not chr.getWorld().isReboot():
    execfile("scripts/quest/undefined.py")
else:
    sm.setSpeakerID(9010000)
    sm.sendNext("Pets can pick up items for you. Puffram also has Auto HP and Auto MP skills. You can choose which potions to use in the Pet tab of your Equipment window.")
    if sm.sendAskYesNo("Would you like your 3-day Puffram and Tot's Badge now? Make room in your Cash and Equip inventories before claiming them."):
        result = sm.claimBeginnerReward(61643)
        sm.sendSayOkay(BeginnerRewards.message(result))
    sm.dispose()
