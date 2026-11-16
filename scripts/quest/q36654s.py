# [Silent Crusade] Leafre in Danger - start
execfile("scripts/quest/_silent_crusade.py")

if boxAsk(STARLING_EXCAVATION, "It's been a while. We need to talk about something important. Do you have a moment?"):
    boxSay(STARLING_EXCAVATION, "Very well, go find Bastille. ")
    sm.startQuest(parentID)
sm.dispose()
