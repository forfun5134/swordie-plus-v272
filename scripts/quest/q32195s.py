# 32195 Deckhand - start
LILIN_IN_RIENA = 1510009
DECKHAND = 1142629

sm.setSpeakerID(LILIN_IN_RIENA)
sm.sendNext("I've heard of you in stories, you know. You did some great work! As expected, of course. I knew you would be able to handle something like this, even though it was a sudden request.")
sm.sendSay("Anyway, I never would have expected that such a suspicious organization would be responsible for the water level rising. Whatever they're up to, they need to be stopped.")
sm.sendSay("I know #bsomeone who help us in a situation like this#k... But, I'd rather not send him a letter, unless it was absolutely necessary...")
sm.sendSay("Anyway, it seems that the Seals, Malamutes, and Penguins are getting along together, too. They were always fighting each other... I guess they had to unite against an outside enemy to protect their home together. And I learned a lot, too.")
sm.sendSay("Thank you so much for your hard work. ")
sm.startQuest(parentID)
sm.giveItem(DECKHAND)
sm.completeQuest(parentID)
sm.dispose()
