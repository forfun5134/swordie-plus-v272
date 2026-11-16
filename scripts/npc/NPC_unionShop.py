from net.swordie.ms.client.character.challenger import ChallengerWorld

if ChallengerWorld.isChallenger(chr):
    sm.systemMessage("You can't use the Legion Coin Shop in Challenger World.")
else:
    sm.openShop(9010111)
