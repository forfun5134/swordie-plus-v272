# [Lynn] A Wide, New World - start
execfile("scripts/quest/_dialogue.py")

LYNN = 9401784
PENNI = 9401799
PAN = 9401796
ELLINEL_QUEST = 32148
QUEST_ALERT = 1099
GIANT_TREE = 101030000


def say(inner, text, first=False):
    boxSpeaker(inner, BOX_CLOSEABLE, 1)
    if first:
        sm.sendNext(text)
    else:
        sm.sendSay(text)


say(LYNN, "#face0#So this is...", True)
say(PENNI, "#face0#Yep, this is Maple World. What do you think?")
say(LYNN, "#face0#It's interesting. Way different than the forest.")
say(LYNN, "#face0#...I don't know where we ought to go first, though.")
say(PAN, "#face0#A lot of people say that when they first get here.")
say(PENNI, "#face0#Ah, I know one place that could use your help. Do you want to go there?")
say(LYNN, "#face0#My help?")
say(PENNI, "#face0#Yeah, I saw they were in trouble when I happened to fly out that way.")
say(PAN, "#face0#Let's go help 'em out, then!")
boxSpeaker(LYNN, BOX, 1)
if not sm.sendAskAccept2("#face0#Well...\r\n\r\n#b* If you accept, you will move to the <Ellinel Fairy Academy> Theme Dungeon entrance."):
    sm.dispose()
sm.setQRValue(ELLINEL_QUEST, "1")
sm.setQuestEx(QUEST_ALERT, "qid", str(parentID))
sm.startQuest(parentID)
sm.playSound("Sound/UI.img/Invited", 100)
sm.warp(GIANT_TREE)
sm.dispose()
