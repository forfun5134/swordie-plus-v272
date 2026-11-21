# Luxe Sauna Coupon: restores 30 minutes of Luxe Sauna usage.
# UI.wz UIVipSauna charge/ticketTick = 360, and reward conditions read quest 600191's bonusTotal in 5-second ticks.
SAUNA_QUEST = 600191
KEY = "bonusTotal"
TICKS = 360  # 30 minutes / 5 seconds

current = sm.getQRValue(SAUNA_QUEST, KEY)
total = (int(current) if current else 0) + TICKS
sm.setQRValue(SAUNA_QUEST, KEY, str(total))
sm.consumeItem()
sm.sendSayOkay("Luxe Sauna usage restored by #b30 minutes#k. (Stored: #b%d minutes#k)" % (total * 5 // 60))
