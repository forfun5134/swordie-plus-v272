# Luxe Sauna Room: bonusTotal is stored in 5-second ticks (UI.wz UIVipSauna ticketTick 360 = 30 minutes).
total = sm.getQRValue(600191, "bonusTotal")
if total:
    sm.createClock(int(total) * 5)
else:
    # older records used this key, in seconds
    total = sm.getQRValue(518, "totalIncCount")
    if total:
        sm.createClock(int(total))
