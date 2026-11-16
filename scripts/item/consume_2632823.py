# 1-of-3 Event Ring Selector Coupon
from net.swordie.ms.client.character.items import GiftBoxes

MAPLE_ADMINISTRATOR = 9010000
TENEBRIS_EXPEDITION_RING = 1114311
GLORY_GUARD_RING_JUSTICAR = 1114316
AWAKE_RING = 1114322
RINGS = [(TENEBRIS_EXPEDITION_RING, "Tenebris Expedition Ring"), (GLORY_GUARD_RING_JUSTICAR, "Glory Guard Ring: Justicar"),
         (AWAKE_RING, "Awake Ring")]

sm.setSpeakerType(4)
sm.setSpeakerID(MAPLE_ADMINISTRATOR)
text = "Please select the #r#eevent ring#k#n you'd like.\r\n"
for i in range(len(RINGS)):
    text += "\r\n#L%d# #b#e%s#n#k#l" % (i, RINGS[i][1])
choice = sm.sendNext(text)
if 0 <= choice < len(RINGS):
    ring = RINGS[choice][0]
    if sm.sendAskYesNo("Are you sure you want the following item?\r\n\r\n#e[Selected Item]#n\r\n #i%d:# #t%d:#" % (ring, ring)):
        if not GiftBoxes.openSelected(chr, parentID, ring, "Rare"):
            sm.sendSayOkay("You don't have enough space in your Equip inventory to receive the reward.")
