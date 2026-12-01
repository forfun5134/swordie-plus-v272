# Reality (9063972), Inside the Mind: Escape (993301701): the run's rewards (SpecterBlast#reward: the weekly EXP and
# the 2 / 4 clear coupons), then back to Where the Mind Blooms. The 390-second medal is claimed from the Event List.
from net.swordie.ms.client.character.events import SpecterBlast

HUB = 993301700

lines = SpecterBlast.reward(chr)
if lines.size() > 0:
    text = "#e<Specter Blast>#n\r\n"
    for i in range(lines.size()):
        text += "\r\n" + lines.get(i)
    sm.sendNext(text)
if sm.sendAskYesNo("You come back to your senses.\nReturn to #bWhere the Mind Blooms#k?"):
    sm.warp(HUB, 0)
sm.dispose()
