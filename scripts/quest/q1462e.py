# 1462 Arcane Stone of Maple World, end
GODDESS_OF_MAPLE_WORLD = 1540942
SPIEGELETTE = 9063744
BOX = 37
GREAT_TEMPLE_INTERIOR = 400000001
MAPLE_GUIDE_5TH_JOB = 102620

sm.setSpeakerType(3)
sm.setParam(4)
sm.setInnerOverrideSpeakerTemplateID(GODDESS_OF_MAPLE_WORLD)
sm.sendNext("It is a simple question, really.")
sm.sendSay("What is it that you cherish the most in this world?\r\n\r\n#L0#My vassals#l\r\n#L1#Helping the people I've met.#l")
sm.setParam(16)
sm.sendSay("What I cherish, you ask?")
sm.sendSay("Well, I can't say I ever considered it when I was in Tynerum.")
sm.sendSay("There, it was a matter of conquer or be conquered. All I sought was to bring those who interested me to heel.")
sm.sendSay("But...since traveling to Maple World, I find myself bemused with the gratitude I'm showered with over such trivial things.")
sm.sendSay("Yet...I cannot deny the feeling has grown on me.")
sm.sendSay("I treated my vassals with dignity, but never thought much of the act. But to my surprise, they've repaid that dignity with thoughtfulness--albeit, at times, misplaced thoughtfulness.")
sm.sendSay("Still, they've show me that there is more to ruling than strength alone.")
sm.sendSay("Though, I'm still debating a fitting punishment for their colluding against me.")
sm.sendSay("I suppose it would be my loyal vassals.")
sm.setParam(4)
sm.setInnerOverrideSpeakerTemplateID(GODDESS_OF_MAPLE_WORLD)
sm.sendSay("I see. That must not have been easy to answer. People have many things that are precious to them. There is no right answer... I simply wanted to know where your priorities lie.\r\n\r\n#b#i2435734:# #t2435734:# x1")
sm.completeQuest(parentID)
sm.setParam(5)
sm.sendSay("This #bArcane Stone#k will awaken a new power within you, hero.")
sm.setParam(3)
sm.sendSay("You passed the test of the goddess, and received the Arcane Stone. Find the other goddesses.\r\n\r\n#b#p1540943##k: Pantheon's #b#m400000001##k\r\n#b#p1540944##k: Dark World Tree's #b#m105300000##k")
sm.setParam(BOX)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELETTE)
sm.sendSay("#face0#Now that you've met the #bGoddess of Maple World#k, it's time to meet the #bGoddess of Grandis#k.\r\n\r\n\r\nI'll whisk you away to the #bGreat Temple Interior#k!\r\n\r\n#r* Accept to be moved to the Great Temple Interior.")
sm.warpInstanceOut(GREAT_TEMPLE_INTERIOR)
sm.dispose()
