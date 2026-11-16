# 1460 5th Job: Call of the Erdas, end
from net.swordie.ms.ext import ServerHooks

MEMORY_KEEPER = 2140001
COMMUNING_WITH_ERDA = 450000200

sm.setSpeakerType(3)
sm.setParam(4)
sm.setInnerOverrideSpeakerTemplateID(MEMORY_KEEPER)
if ServerHooks.isAutomated(chr):
    sm.setQuestEx(parentID, "see", "1")
if sm.getQuestEx(parentID, "see") != "1":
    sm.sendNext("#h0#... Your reputation precedes you. I have reached out to you to share what I have discovered. There is something... odd... occurring in our world.\r\n\r\n#b#L0#Something... odd? With a dramatic pause, like that?")
    sm.sendNext("Have you heard of the #eErdas Flow#n, the energy that makes up this world?\r\n\r\n#b#L0#Erdas?")
    sm.sendNext("I shall take that as a no, then. Erdas are like living energy, undergoing a constant cycle of creation and destruction. They are the link between Maple World and other worlds, being the most basic building block of reality.\r\n\r\n#b#L0#That sounds super important.")
    sm.sendNext("Indeed. Without the Erdas, nothing would exist. And that is why we were terribly concerned to discover that Erdas seem to be slowly... disappearing.\r\n\r\n#b#L0#Wait, what? Disappearing?")
    sm.sendNext("This is something you must see for yourself. Once you do, your entire perception of our world will change.")
    if sm.sendAskYesNo("Allow me to teach you the art of observing Erdas. Please, close your eyes...\r\n\r\n#b(Accepting will take you to a place beyond perception...)"):
        sm.warpInstanceIn(COMMUNING_WITH_ERDA)
    sm.dispose()
sm.sendNext("Do you see now? Do you understand the importance of the Erdas?\r\n\r\n#b#L0#I... talked to them.")
sm.sendNext("You spoke to the Erdas? Can this be true? I have observed the Erdas my whole life, but never have I communicated with them in any way.")
sm.sendNext("If the Erdas spoke to you... Then you have a grander fate than I suspected. The Erdas wish to give you their power, so that you can protect them.\r\n\r\n#b#L0#That sounds sweet! How does it work?")
sm.completeQuest(parentID)
sm.sendSayOkay("Give me a minute. I must judge if you are prepared to embrace the power of another dimension.#k")
sm.dispose()
