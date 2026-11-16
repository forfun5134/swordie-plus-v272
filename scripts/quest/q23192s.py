# 23192 [Verne Mine] A Surprising Gift - start
execfile("scripts/quest/_verne_mine.py")

line(ULRIKA, "#face0#Wait! You there!", True)
line(0, "...?", param=BOX_THOUGHT)
line(ULRIKA, "#face0#You helped Jun before, right? I never said thanks for that. So, uh, thanks.")
line(ULRIKA, "#face1#Turns out you weren't a Black Wing spy after all. In fact, you're a downright do-gooder. I approve.")
line(ULRIKA, "#face0#Anyway, take this! ")
line(ULRIKA, "#face0#It's a note for you!")
line(0, "Oh? Who's it from?", param=BOX_THOUGHT)
line(ULRIKA, "#face0#Don't ask me! I'm just the messenger. Anyway, congrats again for not being a stinky bad guy.")
if ask(ULRIKA, "#face0#I delivered the note, so we're good, right?"):
    sm.startQuest(parentID)
    line(0, "#fc0xFFbfbfbf#(You read the note that Ulrika gave you.)", True, param=BOX_THOUGHT)
    line(0, "#b'We've been watching you for a while now. Come to the garden, but you must come alone.'#k", param=BOX_THOUGHT)
    line(0, "#fc0xFFbfbfbf#(Could this be a note from the Resistance...?)", param=BOX_THOUGHT)
    line(0, "#fc0xFFbfbfbf#(It might be a good idea to go and check it out.)", param=BOX_THOUGHT)
sm.dispose()
