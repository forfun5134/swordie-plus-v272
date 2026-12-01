# 993301701 - Specter Blast : Inside the Mind: Escape. After Leave before the clear GMS says
# this ~2 s in and sends the player back to Where the Mind Blooms (it did not wait for the click; Inferred here).
from net.swordie.ms.client.character.events import SpecterBlast

HUB = 993301700

if SpecterBlast.takeLeftUncleared(chr):
    sm.sendDelay(2000)
    sm.setSpeakerType(3)
    sm.setParam(2)
    sm.sendNext("Failed to enter the mind. You're about to return to your previous location.")
    sm.warp(HUB, 0)
sm.dispose()
