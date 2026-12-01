# Collecting a finished shopping trip's furnishing, as GMS 272.3 does from the Shopping tab (packet capture
# gms-20261122-091333; docs/home-shopping.md): the item goes to the inventory with the item-gained effect, record 500778
# is closed (Home.closeShoppingTrip), and the caretaker shows it. GMS sends controller RPC 57 with empty arguments.
from net.swordie.ms.client.character.home import Home

manager = Home.caretakerOf(chr)
item, count = Home.shoppingReward(chr)

if Home.shoppingFinished(chr) and item > 0 and manager != 0:
    if not sm.canHold(item, count):
        pass  # not captured: what GMS does with a full inventory (the trip stays waiting here)
    else:
        sm.giveItem(item, count)
        Home.closeShoppingTrip(chr)
        sm.resetParam()
        sm.setSpeakerID(0)
        sm.setParam(0x24)
        sm.setSpeakerType(3)
        sm.setColor(1)
        sm.setInnerOverrideSpeakerTemplateID(manager)
        sm.sendSay("#face1#Look, I bought this #b#i%d,Count:%d:# #t%d,Count:%d##k!" % (item, count, item, count))
sm.dispose()
