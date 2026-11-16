# 23181 [Verne Mine] Maybe They Will Pass It On - start
execfile("scripts/quest/_verne_mine.py")

line(ALBERT, "#face0#I've packaged together some food, money, and clothes.", True)
if ask(ALBERT, "#face0#Will you please deliver this to #b#p2152016##k, one of the Black Wing Watchmen? He has delivered items to #p2154004# before, so I'm sure he will do it again this time."):
    if sm.canHold(ALBERTS_BOX, 1):
        sm.startQuest(parentID)
        sm.giveItem(ALBERTS_BOX)
        line(ALBERT, "#face0#Who would've thought a former Council President would have to deal with a Black Wing Watchman? I made an oath to protect this town...", True)
        line(ALBERT, "#face0#It would have been better if they had taken me prisoner instead...")
    else:
        line(ALBERT, "#face0#I wanted to give you this package, but I can't right now... Could you clear some space in your inventory?", True)
sm.dispose()
