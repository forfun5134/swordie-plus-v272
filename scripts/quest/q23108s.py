# 23108 The First Mission - start
execfile("scripts/quest/_edelstein_resistance.py")

line(BELLE, "#face1#Now that you're part of the Resistance, we should down to business. I would love to start by attacking the Black Wings right away...", True)
line(BELLE, "#face0#But unfortunately, I'm not in charge of external missions. That's #b#p2151003#'s#k domain.")
if accept(BELLE, BELLE_RESISTANCE, "#face0#So go get your mission from #p2151003#."):
    begin(parentID)
    line(BELLE, "#face0#In town, you're just an ordinary citizen. But at the hideout, you're a member of the Resistance, ready to roll whenever duty calls. Don't worry, you'll get used to it.", True)
sm.dispose()
