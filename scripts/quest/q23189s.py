# 23189 [Verne Mine] Gabrielle's Request 2 - start
execfile("scripts/quest/_verne_mine.py")

if ask(GABRIELLE, "#face0#I know I might be asking for a lot, but could you do me another favor?"):
    sm.startQuest(parentID)
    line(GABRIELLE, "#face0#Thank you very much. This is the #rintel document#k I secretly wrote while staying here. I wrote as much information on the Black Wings as possible.", True)
    line(GABRIELLE, "#face0#Take this intel and the #t4032768# you gathered to #p2152018# in town. I'm sure that he'll know what to do.")
    line(GABRIELLE, "#face0#Don't worry, I made sure the #t4032768# is in with the document.")
sm.dispose()
