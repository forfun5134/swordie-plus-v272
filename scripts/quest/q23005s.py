# 23005 Request from a Mascot - start
execfile("scripts/quest/_edelstein_resistance.py")

line(CHECKY, "#face1#Hey, #h0#. What are you doing here? I'm busy handing out fliers.", True)
if confirm(CHECKY, CHECKY_NPC, "#face1#Huh? The headmaster told you to help people? Really? Then could I ask you for a favor?"):
    line(CHECKY, "#face1#Okay, near the entrance to Edelstein's Free Market you can find a bulletin board. It's just over to the right a bit. I want you to #bpost the flier I just gave you on the bulletin board.#k It should be a cinch to find. The big, bold 'Click' is a total giveaway.", True)
    begin(parentID)
sm.dispose()
