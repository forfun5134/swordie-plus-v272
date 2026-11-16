# [Silent Crusade] To the Past - start
execfile("scripts/quest/_silent_crusade.py")

say(BASTILLE_LEAFRE, "What did you learn?")
nightWalker = 1400 <= chr.getJob() <= 1412
if nightWalker:
    you(BASTILLE_LEAFRE, "#bI found a path to some other timey-wimey dimensional place! It was neat! Oh, also, the Goddess of Time was there!")
else:
    you(BASTILLE_LEAFRE, "#bI found a path to some other dimension. The Goddess of Time was there.")
say(BASTILLE_LEAFRE, "Rhinne, the Goddess of Time?! What happened? Please explain in detail.")
you(BASTILLE_LEAFRE, "#bArkarium went to the past to get rid of the heroes!" if nightWalker else "#bArkarium went to the past to get rid of the heroes.")
say(BASTILLE_LEAFRE, "!!! Why would he do that?!")
you(BASTILLE_LEAFRE, "#bIs he trying to make sure the Black Mage was never sealed in the first place? ")
say(BASTILLE_LEAFRE, "That makes sense, but the Black Mage has already been resurrected. It would be more efficient for him to plan for the future...")
say(BASTILLE_LEAFRE, "Oh, wait. Heroes are the biggest threat to the Black Mage. Without the heroes, the Black Mage would never have been sealed. It seems like he's trying to get rid of the heroes so that the seal doesn't happen again. If that's not it...")
you(BASTILLE_LEAFRE, "#bOr... ")
say(BASTILLE_LEAFRE, "It could be both. Whatever his intentions, Arkarium is certainly trying to bring harm to the heroes.")
if ask(BASTILLE_LEAFRE, "That would be a disaster! We must chase after Arkarium and stop him before he's able to carry out his plan in the past! Are you ready?"):
    say(BASTILLE_LEAFRE, "Go through the crack. #bLora#k and #bStarling#k will meet you there. I'm counting on you three to beat Arkarium!")
    sm.startQuest(parentID)
sm.dispose()
