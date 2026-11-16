# [Guild Castle] Confronting the Puppet of Greed (66656) - back out of the castle, thinking it over; hands in the quest
execfile("scripts/quest/_guild_castle.py")
BOX_FLIP = 57
PARTY_NOTICE = 153

particles(True)
sm.setSpeakerType(3)
sm.setParam(BOX_FLIP)
sm.setColor(1)
sm.sendNext("The energy that protected me still lingers over me.")
sm.sendSay("Benedict said the #fc0xFFEDAEFF#Energy Stone#k reacted to me.")
sm.sendSay("But... just as Jack has said that his #rsword energy#k was useless, I wasn't able to damage #fc0xFFff6600#Grader#k at all with my sword.")
sm.setParam(PARTY_NOTICE)
sm.sendSay("What a powerful foe indeed. Rather than giving up, I should try again with trustworthy allies, and not alone.\r\n\r\n#fc0xFFFFF612#* You need a #eparty of 5 or more#n from the same guild to fight against Grader.After forming a party, enter through the <[Guild Castle] Calming the Burning Desire> quest from the notifier on the left. ")
sm.completeQuest(parentID)
particles(False)
sm.dispose()
