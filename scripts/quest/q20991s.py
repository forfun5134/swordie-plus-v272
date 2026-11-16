# 20991 [Verne Mine] This Is Why Newbies Are No Good - start
execfile("scripts/quest/_verne_mine.py")

line(BUCK_TEETH, "#face0#I swear, newbies these days think they can just stand around whispering suspiciously. You're on the clock here, get back to work!", True)
line(BUCK_TEETH, "#face0#What do you mean you don't know what you're supposed to be doing?")
if ask(BUCK_TEETH, "#face0#Those #rRacocos#k are causing a fuss in the mine shaft again. Go teach them and their grubby little mitts a lesson. #r50#k should be plenty.\r\n\r\n #b(If you accept, you will move to Shaft 1.)#k"):
    sm.startQuest(parentID)
    line(BUCK_TEETH, "#face0#Then quit staring at me and get moving! Actually, I'll just send you there myself.", True, param=BOX)
    sm.warp(SHAFT_1)
sm.dispose()
