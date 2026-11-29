# Genesis Pass Plus (window 1792): the Purchase button in the Premium Rewards row.
# GMS: "For 30,000 NX, purchase the Genesis Pass Plus Premium Rewards Ticket".
from net.swordie.ms.world.field import GenesisPassPlus

if sm.sendAskYesNo("Buy the #bGenesis Pass Plus Premium Rewards Ticket#k for #b30,000 Cash#k?\r\n\r\n"
                   "It unlocks the Premium Reward column of every weekly boss mission."):
    sm.sendSayOkay(GenesisPassPlus.buyPremium(chr))
else:
    sm.sendSayOkay("The purchase was cancelled.")
sm.dispose()
