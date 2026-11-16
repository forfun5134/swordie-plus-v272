# Speech and balloon helpers for the Mushroom Castle Banquet Hall scenes (execfile).
DISGUISED_MINISTER = 1302103


def say(speaker, text):
    sm.setSpeakerType(3)
    sm.setSpeakerID(speaker)
    sm.setParam(33)
    sm.setColor(1)
    sm.sendNext(text)


def balloon(text, npc=0, idx=0, link=0, align=0, y=0, normal=True, time=2000):
    sm.speechBalloonForUser(normal, idx, link, text, time, align, 0, y, 0, 4, npc)


def question(text):
    sm.sendDelay(2000)
    balloon(text, DISGUISED_MINISTER, y=-20)
