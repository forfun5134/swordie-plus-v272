# 23183 [Verne Mine] Halt! Spy! - start
execfile("scripts/quest/_verne_mine.py")

line(ULRIKA, "#face0#Hey, you! Yeah, you--I saw you talking to that #rtraitor#k. Don't pretend like you don't know what I'm talking about!", True)
line(ULRIKA, "#face0#Didn't anyone tell you #bWonny's#k a traitor? People from Edelstein shouldn't have nothing to do with the Black Wings!")
line(ULRIKA, "#face0#Hmph! Keep denying it all you want. You might trick the others, but you can't fool me! You're definitely a #rBlack Wing Spy#k.")
line(ULRIKA, "#face0#I'm gonna tell the #bResistance#k on you, and they'll come take you away!")
if ask(ULRIKA, "#face0#Unless you agree to help me out, that is... Heheheh. What do you say?"):
    sm.startQuest(parentID)
    line(ULRIKA, "#face0#That's more like it. My friend #bJun#k here needs help. He can give you the details himself.", True)
sm.dispose()
