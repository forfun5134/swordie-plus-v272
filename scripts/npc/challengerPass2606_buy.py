# Challenger Pass (window 1800): the Purchase buttons buy a pass for 19,800 Cash.
from net.swordie.ms.client.character.challenger import ChallengerPass

try:
    premium = int(premium)
except NameError:
    premium = 0

name = "Challenger Premium Pass" if premium else "Challenger EXP Pass"
if sm.sendAskYesNo("Buy the #b%s#k for #b19,800 Cash#k?\r\n\r\nIt is activated right away." % name):
    sm.sendSayOkay(ChallengerPass.buyWithCash(chr, premium != 0))
else:
    sm.sendSayOkay("The purchase was cancelled.")
sm.dispose()
