# Character Select Theme Coupon - Lethe's Mansion (Etc.wz customLoginTheme.img id 9)
from net.swordie.ms.client import QuickStart

THEME = 9

user = chr.getUser()
if user is None:
    sm.sendSayOkay("You must be logged in to use this coupon.")
else:
    QuickStart.saveTheme(user, THEME)
    sm.consumeItem()
    sm.sendSayOkay("The #bLethe's Mansion#k character select theme has been selected. Log out to see it.")
