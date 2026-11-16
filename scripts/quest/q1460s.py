# 1460 5th Job: Call of the Erdas, start
from java.time import LocalDateTime, ZoneOffset
from java.time.format import DateTimeFormatter

MEMORY_KEEPER = 2140001
MEMORY_KEEPERS_ROOM = 270010111
GUIDE_TIMER = 1480
START_TIME_FORMAT = DateTimeFormatter.ofPattern("yy/MM/dd/HH/mm")

sm.setSpeakerType(3)
sm.setParam(4)
sm.setInnerOverrideSpeakerTemplateID(MEMORY_KEEPER)
sm.sendNext("You have come far in the pursuit of rare and incredible power. But in your journeys, did you ever find yourself lost, or unsure of how to proceed?")
if sm.sendAskYesNo("We have meditated on this problem for ages, and at last we may have a solution. Not just for finding power, but for surpassing your limits. If you are interested, come find me in the Temple of Time.\r\n\r\n#b(Accepting will take you to the Temple of Time for your #e5th Job Advancement#n.)#k"):
    sm.startQuest(parentID)
    sm.setQuestEx(GUIDE_TIMER, "startTime", LocalDateTime.now(ZoneOffset.UTC).format(START_TIME_FORMAT))
    if field.getId() != MEMORY_KEEPERS_ROOM:
        sm.warp(MEMORY_KEEPERS_ROOM, 0)
sm.dispose()
