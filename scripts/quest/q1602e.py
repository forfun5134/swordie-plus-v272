# [Silent Crusade] The Mysterious Woman - end
execfile("scripts/quest/_silent_crusade.py")

say(STARLING, "Did you defeat Crimson Rock?")
nightWalker = 1400 <= chr.getJob() <= 1412
you(STARLING, "#bYeah, but how did you know its name?" if nightWalker else "#bYes, but how did you know its name?")
say(STARLING, "It, um, it told me its name when it stole my bag.")
you(STARLING, "#bIf you say so. But Crimson Rock didn't have your bag.")
say(STARLING, "Forget about the bag. What matters is that you beat the bad guy. Not too shabby.")
you(STARLING, "#bUh...thank you?" if nightWalker else "#bHmm...")
say(STARLING, "I still can't shake the feeling that I know you... Whatever. I'll see you around. Actually, can you do me another favor?")
say(STARLING, "I'll meet you at the #r#m102040200##k. I'll explain the rest later. Use the ticket I gave you to get there.")
if sm.hasQuest(parentID):
    sm.completeQuest(parentID)
sm.dispose()
