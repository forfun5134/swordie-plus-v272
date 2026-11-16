# 23004 Request from a Streetsweeper - start
execfile("scripts/quest/_edelstein_resistance.py")

line(BRIGHTON, "#face7#Ah, #h0#! Isn't it beautiful today? What brings you here? Shouldn't you be out playing?", True)
line(BRIGHTON, "#face7#Hm? The headmaster asked you to help the townspeople?\r\n#b(He gives you a knowing smile and a wink.)#k")
line(BRIGHTON, "#face7#Then I'll gladly accept your offer to help! Downtown Edelstein is sparkling clean because I sweep every day, but that's not the case for the outskirts of town.")
if confirm(BRIGHTON, BRIGHTON_NPC, "#face7#Would you be so kind as to clean the outskirts for me?"):
    line(BRIGHTON, "#face7#Okay! Then eliminate the #r#o0150002# enemies#k there and bring me the #b#t4000597# items#k that they toss all over the place. I think #b5#k should be enough to clean the streets. Thanks!", True)
    begin(parentID)
sm.dispose()
