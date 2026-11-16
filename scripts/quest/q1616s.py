# [Silent Crusade] Starling's Proposal - start
execfile("scripts/quest/_silent_crusade.py")

say(STARLING_EXCAVATION, "How would you like to help protect the peace of Maple World?")
boxYou("#bUh... sorry?")
if ask(STARLING_EXCAVATION, "I think you just might be good enough. I want you to join us."):
    say(STARLING_EXCAVATION, "Excellent. Find #bBastille#k in Edelstein. He'll fill you in. He's the dapper fellow with the puppy. Don't make me regret this!")
    sm.startQuest(parentID)
sm.dispose()
