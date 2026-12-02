# Espresso Machine (furniture 2672133): "Click on Espresso Machine to obtain Homemade Espresso Victoriano, up to 3 per
# day." (MapleStory Wiki, Home). GMS dailies reset at 00:00 UTC.
import time

HOME_QR = 89999941  # server-only record: Home dailies (espresso = day:count)
KEY = "espresso"
ITEM = 2631776  # Homemade Espresso Victoriano
PER_DAY = 3

today = time.strftime("%Y%m%d", time.gmtime())
day, _, count = (sm.getQRValue(HOME_QR, KEY) or "").partition(":")
count = int(count) if day == today and count.isdigit() else 0
if count >= PER_DAY:
    sm.chat("You can't get any more today.")
elif not sm.canHold(ITEM, 1):
    sm.chat("Make room in your Use inventory first.")
else:
    sm.giveItem(ITEM, 1)
    sm.setQRValue(HOME_QR, KEY, "%s:%d" % (today, count + 1))
sm.dispose()
