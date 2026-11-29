# 1461 5th Job: Blessings of the Goddess, start
from net.swordie.ms.constants import QuestConstants
from net.swordie.ms.enums import InvType
from net.swordie.ms.ext import ServerHooks

MEMORY_KEEPER = 2140001
SPIEGELETTE = 9063744
BOX = 37
HENESYS_BOWMAN_SCHOOL = 100000201
GODDESS_QUESTS = [1462, 1463, 1464]
RECORD_OF_POWER = QuestConstants.FIFTH_JOB_QUEST
MAPLE_GUIDE_5TH_JOB = 102620

if ServerHooks.isAutomated(chr):
    if not sm.hasQuest(parentID) and not sm.startQuestIfAble(parentID):
        sm.dispose()
    missing = [q for q in GODDESS_QUESTS if not sm.hasQuestCompleted(q)]
    if chr.getInventoryByType(InvType.CONSUME).getEmptySlots() < len(missing):
        sm.dispose()
    for q in missing:
        sm.completeQuestNoCheck(q)
    sm.completeQuest(parentID)
    if not sm.hasQuestCompleted(RECORD_OF_POWER):
        sm.completeQuestNoCheck(RECORD_OF_POWER)
        chr.getJobHandler().GiveVSkills(chr)
    sm.dispose()

sm.setSpeakerType(3)
sm.setParam(4)
sm.setInnerOverrideSpeakerTemplateID(MEMORY_KEEPER)
sm.sendNext("If you are ready for your new power, then it is time for you to meet the goddess.")
sm.sendSay("According to legend, the goddesses used Erdas in the darkness of the beginning to sculpt a soul.\r\n\r\nSome say those goddesses' #bability to control the Erda#k can be passed down.")
sm.sendSay("The goddesses act as the conduit between the Erda and the people of their respective worlds.\r\n\r\nI will show you the path. You will speak to them yourself.")
if sm.sendAskYesNo("#fUI/tutorial.img/5skill/0/0#\r\n\r\nThe portal to the Goddess of Maple World can be found at the\r\n#bBowman Instructional School in Henesys#k. The Goddess of Grandis can be found in the #bGreat Temple Interior in Pantheon#k. And the Goddess of Tynerum can be found at the #bDeserted Camp at the Dark World Tree#k. If anyone can find their way to the goddess, it is you."):
    sm.startQuest(parentID)
    sm.setParam(5)
    sm.sendNext("Come back to me anytime you're lost.\r\n\r\n#b(Seek out the goddesses, who are scattered far and wide.)#k")
    sm.setParam(BOX)
    sm.setColor(1)
    sm.setInnerOverrideSpeakerTemplateID(SPIEGELETTE)
    sm.sendSay("#face0#What say you pay a visit to the goddesses scattered across the lands? Start at the #bBowman Instructional School#k in Henesys.\r\n\r\n#r* You will be moved to the Henesys Bowman Instructional School.")
    if sm.getQuestEx(MAPLE_GUIDE_5TH_JOB, "5start") != "1":
        sm.setQuestEx(MAPLE_GUIDE_5TH_JOB, {"5start": "1", "new": "0"})
    sm.setQuestEx(MAPLE_GUIDE_5TH_JOB, "5step", "3")
    sm.warp(HENESYS_BOWMAN_SCHOOL, 0)
sm.dispose()
