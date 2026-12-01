# Maple Admin
# 9000088
# Nautilus (120000100)
# Opens Ardentmill from Quick Move or the Nautilus NPC.

from net.swordie.ms.client.character import Professions

response = sm.sendAskYesNo("Would you like to visit #m910001000#?")
if response:
    Professions.rememberReturnField(chr)
    sm.warp(Professions.ARDENTMILL)
