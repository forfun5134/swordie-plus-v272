# 38817 [Heliseum] Military Might - Soldier Sparring
EDEA = 3001000
RECLAMATION_HQ_TRAINING_ROOM = 993167530

sm.setSpeakerType(4)
sm.setSpeakerID(EDEA)
sm.sendNext("I hear you've been helping Reclamation HQ. They're doing a lot better now, thanks to you. ")
sm.sendSay("Now that we're less worried about supplies, we're going to #bfocus on strengthening our fighting power#k. So we're planning to increase the training difficulty for soldiers. ")
sm.sendSay("Our soldiers learned everything they know from protecting Pantheon. Even so, they're unprepared for an opponent as strong as you. So I thought #ryou'd make a good sparring partner#k!")
sm.sendSay("Piston also assured me it would be effective. He even went so far as to say he'd like to spar with you. But that's unnecessary. What we really need is help training the soldiers.")
if sm.sendAskAccept2("Just remember that there's no need to run yourself ragged. Training takes time, and you can take as many breaks as you need. Ready for some sparring matches?\r\n\r\n#e#r* If you accept, you will move to the relevant field.#k"):
    sm.startQuest(parentID)
    sm.warp(RECLAMATION_HQ_TRAINING_ROOM)
sm.dispose()
