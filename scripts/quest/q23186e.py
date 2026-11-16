# 23186 [Verne Mine] How Is My Father? - end
execfile("scripts/quest/_verne_mine.py")

line(ALBERT, "#face0#Ah, you are the one who helped me before. Let me thank you again for what you did. I'm sure #p2154004# received the clothes I sent.", True)
line(ALBERT, "#face0#What? You don't think so? What do you mean? Do you know something that I don't?")
sm.completeQuest(parentID)
line(ALBERT, "#face0#This...is #t4032767#? Then you met with her in the mines...? Is she well? Have the Black Wings mistreated her in any way?!")
line(ALBERT, "#face0#Ah, no, I shouldn't hound you for answers. Thank you for delivering her letter. I'll read it straight away.")
sm.dispose()
