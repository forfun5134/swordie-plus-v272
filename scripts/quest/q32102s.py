# [Ellinel Fairy Academy] You Can Do It
FANZY = 1500010
YOU_CAN_DO_IT = 32102

sm.setSpeakerType(4)
sm.setSpeakerID(FANZY)
sm.setParam(0)
sm.sendNext("Are you asking where we are? Did you follow me without knowing where I was going? This is the forest path to the #bEllinel Fairy Academy#k.")
sm.setParam(2)
sm.sendSay("Ellinel Fairy Academy?")
sm.setParam(0)
sm.sendSay("Yes. #bEllinel#k is an academy where fairy children learn magic.")
sm.setParam(2)
sm.sendSay("But why is it hidden so deep within the forest?")
sm.setParam(0)
sm.sendSay("Did you know that #bEllinia#k used to be a fairy town? Several hundred years ago, after the war with the Black Mage, humans came in and reclaimed the town and it became the #bEllinia#k we know.\r\n")
sm.setParam(2)
sm.sendSay("Then that must mean that fairies live outside of Ellinia, too.")
sm.setParam(0)
sm.sendSay("Some fairies are okay with humans, but others very much are not. It's the same in the #bEllinel Fairy Academy#k. They don't want to mix with humans, and so they disappeared into the forest. That's why the school is far across the lake.\r\n")
sm.setParam(2)
sm.sendSay("You think Cootie got captured by human-hating fairies?")
sm.setParam(0)
if sm.sendAskAccept2("Most likely. I know I thought about using him as a scratching post a few times. Master #bGrendel#k and I tried to befriend the fairies, but they just weren't listening. I think we should use more... forceful methods.\r\n#b#h0##k, let me ask... are you a good swimmer?"):
    sm.sendNext("Why don't you go for a swim! Show us how brave you are, meow... \r\n#b(Cross the lake to the right.)#k")
    sm.startQuestNoCheck(YOU_CAN_DO_IT)
else:
    sm.sendSayOkay("Do you want to jump in the water to amuse me anyway?")
sm.dispose()
