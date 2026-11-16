# [Silent Crusade] Conspiracy - start
execfile("scripts/quest/_silent_crusade.py")

say(RHINNE, "I'm #p2144000#, the Goddess of Time. To be precise, I'm her mind charged with a little bit of power. #h0#, I don't think I'll be able to have a long conversation because I'm so far away from my main body. Listen now, mortal, for we can't waste any...well, you know.\r\n")
you(RHINNE, "#bWhat's going on here?")
say(RHINNE, "The old Guardian of Time, #r#p2144010##k, is trying to do away with the heroes by traveling back to a time before the Black Mage was sealed. You must stop him. \r\n")
you(RHINNE, "#bHow did he manage that?")
if boxAsk(RHINNE, "#p2144010# created a Crack in Time and opened a door to the past. The details are unimportant--all that matters is that you chase him through time and stop him! "):
    boxSay(RHINNE, "For the sake of us all, and for peace in Maple World...")
    sm.startQuest(parentID)
sm.dispose()
