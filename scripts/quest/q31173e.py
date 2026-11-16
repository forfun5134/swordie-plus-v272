# [Silent Crusade] The Last Onyx Dragon - end
execfile("scripts/quest/_silent_crusade.py")

say(AFRIEN, "Thank you. I will take this child from here.")
if sm.hasQuest(parentID):
    sm.completeQuest(parentID)
    say(AFRIEN, "The egg will travel to safety with Freud when he awakens. It is a burden, but one he will oblige gladly for the price we have paid. With this, our hope will be sent into the future.")
sm.dispose()
