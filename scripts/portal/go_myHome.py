# Querencia Town Square, portal goHome (left side): GMS asks where to (GMS 272.3 packet captures 2026-11-21,
# recording-03, and gms-20261122-094643: the player's own box, param 0x18, "Go to my home" / "Exit my home"). "Go to my
# home" goes into your Home as the [Go Home] button does; "Exit my home" takes you back to where you came home from
# (the capture: 450001000, portal 0), as the house door's "Exit my home" does.
from net.swordie.ms.client.character.home import Home
sm.resetParam()
sm.setParam(0x18)
answer = sm.sendNext("#bWhere do you want to go?\r\n#L0# Go to my home#l\r\n#L9# Exit my home#l")
if answer == 0:
    Home.goHome(sm.getChr())  # before dispose(): dispose stops the script
elif answer == 9:
    sm.warp(Home.cameFrom(sm.getChr()), 0)
sm.dispose()
