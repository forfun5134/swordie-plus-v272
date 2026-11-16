# 23187 [Verne Mine] An Attempt to Escape - end
execfile("scripts/quest/_verne_mine.py")

line(BUCK_TEETH, "#face0#Huh? What do you want?", True)
line(0, "#fc0xFFbfbfbf#(I better act really flustered to play this off.)", param=BOX_THOUGHT)
line(0, "Er, is there anyone higher-ranked than you that I could talk to?", param=BOX_THOUGHT)
line(BUCK_TEETH, "#face0#Are you looking down on me because I'm a rabbit? Hey buddy, even though I'm a bunny, I still outrank you! Show me some respect! ")
line(0, "Okay... I found a broken #o6150000#. This must be the work of an intruder!", param=BOX_THOUGHT)
speak(BUCK_TEETH, BOX_CLOSEABLE)
if sm.sendAskYesNo("#face0#What?! Let's go! You! Follow me!\r\n\r\n #b(If you accept, you will move to Shaft Entrance 1.)#k"):
    sm.completeQuest(parentID)
sm.dispose()
