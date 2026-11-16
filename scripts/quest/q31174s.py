# [Silent Crusade] Ruler of the Elves - start
execfile("scripts/quest/_silent_crusade.py")

ESSENCE_OF_AFRIEN = 4033082

say(AFRIEN, "You've rescued Aran and our tribe, but your help is still needed. I assume you saw Mercedes on your way here.")
you(AFRIEN, "#bI did. Mercedes looked worse than Aran. What can I do to help?")
say(AFRIEN, "Do not fear. Mercedes will return one day. The future of the Elves depends upon their ruler, and I have never known Mercedes to shirk responsibility, even at on the verge of death. If you would be willing to lend your powers, the Elven people would owe you much.")
you(AFRIEN, "#bI'd be happy to help.")
if not sm.canHold(ESSENCE_OF_AFRIEN):
    sm.sendSayOkay("Please make some room in your 'etc' inventory.")
    sm.dispose()
say(AFRIEN, "You will feel your energy draining, but do not be alarmed. I will only take from you as much as is needed.", NOT_CANCELLABLE)
say(AFRIEN, "You are a hero to your very core, on par with the greatest I've known. With your strength, I will create a crystal that can save Mercedes from the ravages of the curse. Please give me some time.", NOT_CANCELLABLE)
sm.startQuest(parentID)
if sm.hasQuest(parentID):
    sm.giveItem(ESSENCE_OF_AFRIEN)
    say(AFRIEN, "The #t4033082# is complete. Take this to Mercedes. With it, the lightest touch should restore life.", NOT_CANCELLABLE)
sm.dispose()
