# 23002 Request from a Police Officer - start
execfile("scripts/quest/_edelstein_resistance.py")

line(BELLE, "#face7#Oh my, oh my. A worm just dropped out of a flower pot there... It'll get crushed on the street, I better move it. Err... Wait, is that the right thing to do? Should I be screaming in fright right now...?", True)
line(0, "#fc0xFFbfbfbf#(Huh... Her brow's furrowed so hard, her face looks like a hound dog's. Maybe I should say something...)", param=BOX_THOUGHT)
line(BELLE, "#face6#Huh, #h0#? Oh right--A WORM?! Eeeek!!")
line(BELLE, "#face6#...Anyway, aren't you the one who--\r\nErr, never mind.")
line(0, "Wait, you can't just leave me hanging... The one who what?", param=BOX_THOUGHT)
line(BELLE, "#face6#The one who...has agreed to help the folks in Edelstein. Yup! Uh huh! Isn't that right?")
if confirm(BELLE, BELLE_NPC, "#face6#Well, I do happen to need your help. I want you to eliminate some thorns in my side--or maybe some petals, rather? Can I count on you?"):
    line(BELLE, "#face6#Great! What a relief. Just head west and get rid of #b5 #o0150001# enemies#k in #b#m310020100##k.", True)
    line(BELLE, "#face6#They're causing a huge inconvenience to the people in town.")
    line(BELLE, "#face6#I know I'm a cop, but there's a good reason I can't hunt these monsters myself. It's because... Because... Oh, look at the time! Gotta jet! Remember, hunt 5 #o0150001#s!")
    begin(parentID)
sm.dispose()
