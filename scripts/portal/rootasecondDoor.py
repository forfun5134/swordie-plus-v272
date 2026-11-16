from net.swordie.ms.enums import BossCooldown
from net.swordie.ms.constants import BossConstants

sm.setSpeakerID(1064013) # Second Seal Door
response = sm.sendNext("Would you like to fight Von Bon?\r\n #b#L0#Normal Mode (Level 125+)#l \r\n #L1#Chaos Mode (Level 180+)#l")

if response == 0:
    if sm.getParty() is None:
        sm.createSoloParty()

    if not sm.isPartyLeader():
        sm.sendSayOkay("Please have your party leader enter if you wish to face Von Bon.")
    elif sm.checkParty(BossCooldown.VonBon, 125):
        sm.setNextInstanceDeathCount(5)
        sm.warpInstanceIn(105200100, 0, True) # East Garden
        sm.setInstanceTime(8 * 60)
        sm.setBossCooldown(BossCooldown.VonBon)
elif response == 1:
    if sm.getParty() is None:
        sm.createSoloParty()

    if not sm.isPartyLeader():
        sm.sendSayOkay("Please have your party leader enter if you wish to face Von Bon.")
    elif sm.checkParty(BossCooldown.VonBonHard, 180):
        sm.setNextInstanceDeathCount(5)
        sm.warpInstanceIn(105200500, 0, True) # East Garden
        sm.setInstanceTime(10 * 60)
        sm.setBossCooldown(BossCooldown.VonBonHard)