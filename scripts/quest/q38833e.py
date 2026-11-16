# 38833 [Heliseum] Heliseum or Bust
EDEA = 3001100

sm.setSpeakerType(4)
sm.setSpeakerID(EDEA)
sm.sendNext("The black market's a bit small, isn't it? Well, don't worry. We're not going to stay for long. We just have to get rid of Magnus and reclaim the castle!")
sm.sendSay("I want to start the operation right away, but... It's difficult to scout inside the castle, so we don't exactly know what we're walking into. In addition, we need to shore up the defenses around our new base of operations. Think you can help with that?")
sm.completeQuest(parentID)
sm.giveExp(979409)
sm.dispose()
