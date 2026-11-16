# [Silent Crusade] Suspicious Energy - start
execfile("scripts/quest/_silent_crusade.py")

say(AFRIEN, "The heroes are safe for now. They'll sleep for many years, but someday they will awaken. Thank you.")
say(AFRIEN, "I will say, though, that for a brief moment I sensed an evil presence. It reminded me of the Black Mage. I bet it was #rArkarium#k, as you mentioned.")
you(AFRIEN, "#bWhere did you sense that energy?")
say(AFRIEN, "It's vague, but I think it was in the direction of the #bTemple of Time#k. When the Black Mage was sealed, Freud and I poured all our magic into creating a safety device. We distorted time and space at the point when the Black Mage was sealed so that no one could go back to the #bpast before then#k.")
say(AFRIEN, "But it's different for #bRhinne, the Transcendent of Time#k. Freud is good at time magic, but he's still a human. Goddess Rhinne, who is time itself, can easily ignore a distorted space-time. I think I know why Arkarium didn't show up before us.")
you(AFRIEN, "#bThen, Arkarium is...")
if ask(AFRIEN, "It looks like we're thinking the same thing. Yes, Arkarium must have gone to Goddess Rhinne, who was sealed at the Temple of Time. I want to go after him, but I don't have the strength. So I need you to go to the Temple of Time to check on the situation."):
    say(AFRIEN, "The only way to reach the Temple of Time is to transform into a dragon and fly there. Go to Leafre and find #bTamil#k the Halflinger. He will show you the way.")
    say(AFRIEN, "Hmm? An unexpected question. If Arkarium's goal is to eliminate the heroes, isn't now the best time, when the heroes have fallen? You have a point. ")
    say(AFRIEN, "Even if you can't get rid of Luminous, who was sealed with the Black Mage, he wouldn't do much harm. He'd quietly go into hiding. Attacking the heroes now would make sense.")
    say(AFRIEN, "But he's sly as a snake and I'm sure he has more ulterior motives. First, I need you to go to the Temple of Time.")
    sm.startQuest(parentID)
sm.dispose()
