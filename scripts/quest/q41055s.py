# 41055 Schegerazade's First Riddle - start
SCHEGERAZADE = 2420003
PARAM_2 = 2

sm.setSpeakerType(4)
sm.setSpeakerID(SCHEGERAZADE)
if sm.sendAskAccept2("Things get so dull around here. Would you like to play a game? If you can solve three simple riddles, I will give you something in return."):
    sm.startQuest(parentID)
    sm.sendNext("The first question is this. What is the #bmost precious thing in the desert#k? Talk to me when you've figured it out.")
    sm.setParam(PARAM_2)
    sm.sendSay("(Piece of cake. Do they think I'm dumb or something? Everyone knows you can't survive without hydration.)")
    sm.setParam(0)
sm.dispose()
