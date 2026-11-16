from net.swordie.ms.client.character import MapleTour, RewardPointWallet
if RewardPointWallet.heroic(chr) and chr.getLevel() >= 105 and chr.getInstance() is None:
    if sm.sendAskYesNo("Lulu Spinel is looking for a star for Maple Tour. Visit the MNN Broadcast Station?"):
        sm.startQuest(parentID)
        sm.warp(MapleTour.LOBBY, 0)
else:
    sm.sendSayOkay("You cannot travel to Maple Tour right now.")
