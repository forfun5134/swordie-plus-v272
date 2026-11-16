from net.swordie.ms.client.character import MapleTour, RewardPointWallet
if RewardPointWallet.heroic(chr):
    MapleTour.claimPendingCompletions(chr)
sm.dispose()
