# [Silent Crusade] Root of the Conspiracy - start
execfile("scripts/quest/_silent_crusade.py")

say(RHINNE, "Here we meet again, Explorer. Do you have a moment? I'd like to tell you the story I couldn't tell when I was weak. ")
you(RHINNE, "I told you Arkarium is trying to eliminate the heroes of the past.")
you(RHINNE, "#bYes, but Arkarium didn't touch the wounded, weakened heroes. You would think he'd see that as a golden opportunity.")
say(RHINNE, "True. Arkarium intends to eliminate not only the heroes, but also all those who contributed even a little to the sealing of the Black Mage in the past, such as the Demon. That's why Arkarium didn't touch the heroes in this timeline.")
say(RHINNE, "Also... Arkarium is wicked and cunning, but he also has a fatal flaw. Sometimes jealousy blinds him. He doesn't see the big picture and can be short-sighted. I don't know what he's thinking, but I'm sure there's some ulterior motive.")
say(RHINNE, "I'm sure you heard from Afrien that it's impossible to use Freud's and Afrien's magic to go back to a point before the Black Mage's seal.")
you(RHINNE, "#bYes, and that Arkarium's gunning for Rhinne's power in order to get there.")
if ask(RHINNE, "Right. Explorer, listen. I'm still sealed beyond this tunnel. Please stop Arkarium from taking my power and halt his scheme to taint this world with darkness."):
    say(RHINNE, "I hope you can stop Arkarium before it's too late...")
    sm.startQuest(parentID)
sm.dispose()
