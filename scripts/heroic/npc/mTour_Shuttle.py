from net.swordie.ms.client.character import MapleTour, RewardPointWallet
from net.swordie.ms.world.field.instance.instancehelper import MapleTourInstanceHelper
if not RewardPointWallet.heroic(chr) or chr.getLevel() < 105:
    sm.sendSayOkay("This shuttle is available to Heroic characters at level 105 and above.")
elif chr.getInstance() is not None and isinstance(chr.getInstance().getInstanceHelper(), MapleTourInstanceHelper):
    if sm.sendAskYesNo("Leave this run? An unfinished run gives no coin or wages."):
        chr.getInstance().removeCharNoReentrance(chr)
elif chr.getInstance() is None:
    if sm.sendAskYesNo("Travel to the MNN Broadcast Station?"):
        sm.warp(MapleTour.LOBBY, 0)
