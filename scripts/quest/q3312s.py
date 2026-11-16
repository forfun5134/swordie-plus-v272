# 3312 [Magatia's Secret] Russellon's Items for Experiment
RUSSELLON = 2111009
LAB_UNIT_102 = 261010002

sm.setSpeakerType(4)
sm.setSpeakerID(RUSSELLON)
sm.sendNext("I don't think we've ever met. I see that you're wearing the Alcadno Cape... are you a newcomer? What do you want from me? I am busy right now, but... if you have questions about the experiments, I'll answer them for you... what? What kind of experiment am I conducting?")
sm.sendSay("My name is Russellon, and I am conducting experiments on finding out the cause of all sickness, and finding a cure for it... and my expertise lies in creating poison. I am making something now...just not poison.")
sm.sendSay("Now that I think of it, I am short on the ingredients for the medicine... in order to make one, I think I'll need a human finger grinded in there... maybe yours. Hahaha, I was just kidding. No need to worry about that.")
sm.sendSay("What I actually need is #b#t4031694##k... but it's difficult to find one. What do you think, newbie? Can you help me out here?")
sm.sendSay("#t4031694# can be found through #r#o3110302##k... You don't know where #o3110302# is? Zenumists raise them, of course. It doesn't matter what they'll say, so go to the #bbasement lab of the Zenumist Society#k and bring back as much as you can.")
if sm.sendAskAccept2("You're better off getting #t4031694#s from the #r#o3110303#s#k instead of the #o3110302#s. They both carry what we're looking for, but #o3110303#s have more of them. We need #b5 #t4031694#s#k altogether.\r\n\r\n#b#e(If you accept, you'll travel there immediately.)#n#k"):
    sm.startQuest(parentID)
    sm.warp(LAB_UNIT_102)
sm.dispose()
