from net.swordie.ms.client.character import MapleTour, RewardPointWallet
if RewardPointWallet.heroic(chr) and chr.getFieldID() == MapleTour.LOBBY:
    sm.completeQuest(parentID)
    sm.sendSayOkay("Welcome to MNN! Talk to me to enter the level 200+ studio or check your wages.")
