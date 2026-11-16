# Schoolboys' Note: fourteen idle notes, then the one that points to the bookshelves
from random import choice
from net.swordie.ms.ext import ServerHooks

NOTES = 32158
SECRET_NOTE = 15
SCHOOLBOYS_NOTE = 1500029
IDLE_NOTES = [
    "So... mesmerizing. That head... it sparkles...",
    "I'm sooo booooored. When is class over?",
    "Shame on you, Tosh! Holding hands with girls!",
    "Ephony, you wanna cut class? Let's go play!",
    "I think Tracy has a crush on me. I'm way too popular...",
    "You're a big dummy!",
    "Whoever gets this note is an idiot forever!",
]

read = sm.getQRValue(NOTES, "male")
count = min(int(read) + 1 if read else 1, SECRET_NOTE)
if ServerHooks.isAutomated(chr):
    count = SECRET_NOTE
sm.createQuestWithQRValue(NOTES, "male=%d" % count)
sm.setSpeakerType(3)
sm.setParam(5)
sm.setInnerOverrideSpeakerTemplateID(SCHOOLBOYS_NOTE)
if count < SECRET_NOTE:
    sm.sendNext(choice(IDLE_NOTES))
    sm.setParam(17)
    sm.sendSay("...This is all useless kid stuff! How many more notes do I have to read?")
else:
    sm.sendNext("#b#eI've hidden my secrets under the bookshelves. Don't get caught snooping around!#n#k")
    sm.setParam(17)
    sm.sendSay("Secrets under the bookshelves? I'd better go ask #bCootie#k about these.")
    sm.createQuestWithQRValue(32133, "1", False)
sm.consumeItem()
