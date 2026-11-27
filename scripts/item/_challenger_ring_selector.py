# Challenger special skill ring selector coupons: pick 1 ring.
# Lv. 3 (2832310) and Lv. 4 (2639051) are Challenger World coupons and give the two Challenger rings.
# Lv. 5 (2637912) is not world-restricted and gives the regular special skill rings.
from net.swordie.ms.client.character.challenger import ChallengerWorld

LISTS = {
    2832310: [1113344, 1113345],
    2639051: [1113344, 1113345],
    2637912: [1113122, 1113329, 1113113, 1113114, 1113115, 1113116, 1113098, 1113108, 1113104],
}
CHALLENGER_ONLY = (2832310, 2639051)

sm.setSpeakerID(9010000)
rings = LISTS.get(parentID, [])
if parentID in CHALLENGER_ONLY and not ChallengerWorld.isChallenger(chr):
    sm.sendSayOkay("This coupon can only be used in a Challenger World.")
elif not rings:
    sm.sendSayOkay("This coupon can't be opened.")
else:
    text = "Pick 1 of the following special skill rings:\r\n"
    for i in range(len(rings)):
        text += "#L%d##i%d# #t%d##l\r\n" % (i, rings[i], rings[i])
    selection = sm.sendNext(text)
    if 0 <= selection < len(rings):
        if sm.canHold(rings[selection]):
            sm.giveItem(rings[selection])
            sm.consumeItem()
        else:
            sm.sendSayOkay("Please make room in your Equip inventory first.")
    else:
        sm.sendSayOkay("Nothing was selected.")
