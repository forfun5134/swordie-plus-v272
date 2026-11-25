# Luxe Sauna window's Charge button (UI 1874/1875, button 2008): the Maple Point window (UI 1878) or the coupon
# window (UI 1879).
from net.swordie.ms.client.character.events import LuxeSauna

selection = sm.sendNext("How would you like to charge your Luxe Sauna time?\r\n#b"
                        "#L0#Maple Points (1 hour for 3,000 Maple Points, up to 48 times a week)#l\r\n"
                        "#L1#Luxe Sauna Coupons (30 minutes each)#l")
LuxeSauna.openCharge(chr, selection == 1)
