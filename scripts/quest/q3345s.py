# 3345 [Magatia's Secret] The Black Mage's Pentacle
ALCASTER = 2111027

sm.setSpeakerType(4)
sm.setSpeakerID(ALCASTER)
sm.sendNext("Yes, #r#m261000000# is a town built right above the lab of the Black Mage#k. That's the truth, yet most residents of #m261000000# aren't even aware of it...")
sm.sendSay("Did #p2111002# wind up conducting the experiments described in the notes?")
sm.sendSay("...Sigh. In that case, I have no choice but to give you some of the burden in regards to this event. The experiments conducted by #p2111002# were too risky and reckless, to say the least. He may have believed in the power of the Black Mage, but... the Pentacle he made was made hundreds of years ago. It's probably already weakened considerably since then.")
sm.sendSay("If #p2111002#'s experiment is the cause for the epic explosion, then I am sure the Black Mage's Pentacle is destroyed as well. The fact that the Pentacle served as the foundation of #m261000000#, and if that's destroyed... you get the picture. I suspect that after #p2111002#'s failure, #m261000000# itself might have been negatively affected.")
if sm.sendAskAccept2("In that case... I may need to give you more responsibilities on this matter. Can you do something important for the town of #m261000000#? The town that is polluted with lies and deceit?"):
    sm.sendNext("Good. I want you to take this magic stone with you. This should be one of the three magic stones that have been extracted from the Pentacle made by the Black Mage. I want you to find the other two and place them in the Pentacle.")
    sm.sendSay("With this much power...those three should be enough to stabilize Black Mage's pentacle.")
    sm.sendSay("You'll need to activate the #btop Pentacle, left Pentacle, and the right Pentacle in that order#k, followed by applying pressure on the center of the Pentacle. This should aid the Pentacle in stabilizing its power, which means you are holding the key to the future of #m261000000#! Good luck...")
    sm.startQuest(parentID)
sm.dispose()
