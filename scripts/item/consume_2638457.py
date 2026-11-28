# Luxe Sauna Coupon (item info notConsume): opens the Luxe Sauna coupon window (UI 1879) counting this coupon
# (quest-ex 600190 useItemID). Its Charge button sends In 1216; the server takes the coupons then, 30 minutes each.
from net.swordie.ms.client.character.events import LuxeSauna

LuxeSauna.openCouponWindow(chr, 2638457)
chr.dispose()
