# 15092 [Root Abyss] Chaos Pierre Crusher
ALICIA = 1064002

sm.setSpeakerType(4)
sm.setSpeakerID(ALICIA)
sm.sendNext("#b#h0##k... Thank you for all your help.")
sm.sendSay("I am not completely free, but I've prepared a #bgift#k for the many people that came to Root Abyss to help me.")
sm.sendSay("But I can't give this #bgift#k to just anyone because it's powerful. The last thing is for you to pass my #btest#k and prove your ability. Then I will give you the gift that is given only to the #breal deal#k.")
if sm.sendAskAccept2("What do you think? I know it's not easy, but will you do the #bTest#k anyway?\r\n\r\n#r(Caution: You cannot forfeit the quest once you accept it.)"):
    sm.startQuest(parentID)
    sm.sendNext("Return after defeating #bChaos Pierre #b1 time#k.")
    sm.sendSay("Then I'll give you #i1142903:# #b#t1142903##k as a gift.")
    sm.sendSay("Oh, when you pass the #bDefeat the 4 Chaos Guardians#k test, you will be given the right to take on the challenge for the #i3700339:# #b#t3700339##k that combines the stats of each #bmedal#k.")
    sm.sendSay("Please keep in mind that the defeat of #bChaos Pierre#k will only count when you open the last #btreasure chest#k.")
    sm.sendPrev("I believe in you and will be waiting.")
sm.dispose()
