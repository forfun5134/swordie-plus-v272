# Luxe Sauna coupon window's Charge (In 1216, LuxeSauna#askCoupons): GMS's question, then the charge and the time left.
# Bindings: count, item.
from net.swordie.ms.client.character.events import LuxeSauna

if sm.sendAskYesNo(LuxeSauna.couponQuestion(item, count)):
    if LuxeSauna.chargeCoupons(chr, item, count):
        sm.sendSayOkay(LuxeSauna.chargedText(chr, LuxeSauna.couponMinutes(count)))
