# Challenger Pass (window 1800): the Purchase buttons buy a pass for the run's Cash price (0 is free).
from net.swordie.ms.client.character.challenger import ChallengerPass

try:
    premium = int(premium)
except NameError:
    premium = 0

name = "Challenger Premium Pass" if premium else "Challenger EXP Pass"
price = ChallengerPass.passPrice(chr, premium != 0)
cost_text = "#bfree#k" if price <= 0 else "#b%s Cash#k" % "{:,}".format(price)
if sm.sendAskYesNo("Buy the #b%s#k for %s?\r\n\r\nIt is activated right away." % (name, cost_text)):
    sm.sendSayOkay(ChallengerPass.buyWithCash(chr, premium != 0))
else:
    sm.sendSayOkay("The purchase was cancelled.")
sm.dispose()
