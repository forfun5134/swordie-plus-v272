# [Silent Crusade] Encounter With Lora - start
execfile("scripts/quest/_silent_crusade.py")

say(LORA, "That's enough formalities. This place... Something in the air is different. And the monsters have Sun pretty antsy.")
you(LORA, "#bI heard you were coming with Starling. Where is she?")
say(LORA, "I've been looking for her... We went into the Crack in Time together, but there was no sign of her when I came out. I'm worried the warp in time did something...")
you(LORA, "#bWell, then we need to find #p2144004# pronto! She might be in danger!")
if ask(LORA, "Newcomer, help us find Starling. She's a talented Silent Crusader, so I doubt she's in danger. I'll look nearby, so you should search elsewhere."):
    say(LORA, "#h0#, please find Starling. Please! ")
    sm.startQuest(parentID)
sm.dispose()
