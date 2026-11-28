# 1462 Arcane Stone of Maple World, end. The goddess asks what the player cherishes most; Lethe answers as Lethe, the
# others as GMS has an Explorer answer, and an Explorer then asks her about Sugar.
from net.swordie.ms.constants import JobConstants
from net.swordie.ms.scripts import ScriptManagerImpl

GODDESS_OF_MAPLE_WORLD = 1540942
SPIEGELETTE = 9063744
BOX = 37
SELF = 16
GODDESS = 4
GODDESS_ASIDE = 5
NARRATION = 3
GREAT_TEMPLE_INTERIOR = 400000001

LETHE = JobConstants.isLethe(chr.getJob())
EXPLORER = ScriptManagerImpl.hasExplorerStory(chr.getJob())


def goddess(param):
    sm.setParam(param)
    sm.setInnerOverrideSpeakerTemplateID(GODDESS_OF_MAPLE_WORLD)


sm.setSpeakerType(3)
goddess(GODDESS)
sm.sendNext("It is a simple question, really.")
if LETHE:
    sm.sendSay("What is it that you cherish the most in this world?\r\n\r\n#L0#My vassals#l\r\n#L1#Helping the people I've met.#l")
    sm.setParam(SELF)
    sm.sendSay("What I cherish, you ask?")
    sm.sendSay("Well, I can't say I ever considered it when I was in Tynerum.")
    sm.sendSay("There, it was a matter of conquer or be conquered. All I sought was to bring those who interested me to heel.")
    sm.sendSay("But...since traveling to Maple World, I find myself bemused with the gratitude I'm showered with over such trivial things.")
    sm.sendSay("Yet...I cannot deny the feeling has grown on me.")
    sm.sendSay("I treated my vassals with dignity, but never thought much of the act. But to my surprise, they've repaid that dignity with thoughtfulness--albeit, at times, misplaced thoughtfulness.")
    sm.sendSay("Still, they've show me that there is more to ruling than strength alone.")
    sm.sendSay("Though, I'm still debating a fitting punishment for their colluding against me.")
    sm.sendSay("I suppose it would be my loyal vassals.")
else:
    sm.sendSay("What is it that you cherish the most in this world?\r\n\r\n#L0# ...my friends!#l\r\n#L1# ...the people of Maple World!#l")
    sm.setParam(SELF)
    sm.sendNext("I've made many new friends and allies in my adventures. I would never have grown this strong--or made so many memories--without them.")
    sm.sendSay("I want to protect my friends, who are still out there exploring.")
goddess(GODDESS)
sm.sendSay("I see. That must not have been easy to answer. People have many things that are precious to them. There is no right answer... I simply wanted to know where your priorities lie.\r\n\r\n#b#i2435734:# #t2435734:# x1")
sm.completeQuest(parentID)
sm.setParam(GODDESS_ASIDE)
sm.sendSay("This #bArcane Stone#k will awaken a new power within you, hero.")
sm.setParam(NARRATION)
sm.sendSay("You passed the test of the goddess, and received the Arcane Stone. Find the other goddesses.\r\n\r\n#b#p1540943##k: Pantheon's #b#m400000001##k\r\n#b#p1540944##k: Dark World Tree's #b#m105300000##k")
if EXPLORER:
    sm.sendSay("Goddess, before I leave...can I ask you a question?")
    goddess(GODDESS_ASIDE)
    sm.sendSay("Of course.")
    sm.setParam(NARRATION)
    sm.sendSay("Why don't you come back as Sugar anymore?")
    goddess(GODDESS_ASIDE)
    sm.sendSay("Perhaps I should answer by telling you why I appeared as Sugar in the first place.")
    sm.sendSay("It is the Goddess's duty to protect this world. I was waiting for someone with the power to sense the Gate of Darkness, and to rid Maple World of it once and for all.")
    sm.setParam(NARRATION)
    sm.sendSay("Someone who can... Goddess, are you saying I'm that someone?")
    goddess(GODDESS_ASIDE)
    sm.sendSay("Yes, #h0#. I've been waiting for someone just like you. And I came to witness the goodness of your heart.")
    sm.sendSay("But not only yours, #h0#. Multitudes from around the world are all joined together in their hearts, for the sake of the world they love.")
    sm.sendSay("You mortals have the power to save yourselves. I...help where I can, you might say.")
    sm.sendSay("But perhaps that's enough for today. #h0#, I have one thing to ask of you: please don't ever forget the goodness that lives within.")
sm.setParam(BOX)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELETTE)
sm.sendSay("#face0#Now that you've met the #bGoddess of Maple World#k, it's time to meet the #bGoddess of Grandis#k.\r\n\r\n\r\nI'll whisk you away to the #bGreat Temple Interior#k!\r\n\r\n#r* Accept to be moved to the Great Temple Interior.")
sm.warpInstanceOut(GREAT_TEMPLE_INTERIOR)
sm.dispose()
