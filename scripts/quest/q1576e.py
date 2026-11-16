# 1576 [Azwan] Hilla's Tower
MEDINA = 2183001
EXP = 398895

sm.setSpeakerType(4)
sm.setSpeakerID(MEDINA)
sm.sendNext("As you saw firsthand, the Hilla in that tower is a creation of #rillusion magic#k. That was her specialty, as a shamaness. ")
sm.sendSay("What was it like, being faced with her spellcraft? Could you trust your senses? Her terrible magic can deceive its victims, shatter their resolve, and even claim their lives. ")
sm.sendSay("This awesome power was gifted to her by the Black Mage. It's absolutely chilling.")
sm.completeQuest(parentID)
sm.giveExp(EXP)
sm.sendPrev("If Hilla left her illusion behind in the tower, then she wants people to think she's still there. This means #rHilla is definitely up to something in Maple World#k...")
sm.dispose()
