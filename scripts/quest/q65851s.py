# 65851 [Ranmaru] Call of Princess Sakuno: Stop Mori Ranmaru! - start
execfile("scripts/quest/_dialogue.py")

PRINCESS_SAKUNO = 9130021
HAKU = 9130081
QUEST_ALERT = 1099


def sakuno(text, first=False):
    boxSpeaker(PRINCESS_SAKUNO, BOX_CLOSEABLE, 1)
    if first:
        sm.sendNext(text)
    else:
        sm.sendSay(text)


def haku(text):
    boxSpeaker(HAKU, BOX_CLOSEABLE, 1)
    sm.sendSay(text)


def you(text, first=False):
    setSpeaker(SPEAKER_BOX, 0, BOX_THOUGHT, 1)
    if first:
        sm.sendNext(text)
    else:
        sm.sendSay(text)


sakuno("#face0#I've received important news from the front.", True)
you("Lay it on me!")
sakuno("#face0##b#p9130090##k has been found.")
you("#b#p9130090##k! I saw that little creep in Mu Lung. I wonder what he's up to.")
sakuno("#face0##b#p9130090##k was your classmate, was he not? Is it difficult to face a former friend in battle?")
haku("#face0#Oh, this is not going to end well.")
you("Don't worry about it. I never liked that little punk.")
haku("#face0#What?! I thought you were going to skin me when I asked you that! How come she gets a pass?!")
sakuno("#face0##b#p9130090##k hasn't shown himself near Honnou-ji in some time, but #b#p9130145##k seems to have some idea of his whereabouts.")
you("Where is he?")
boxSpeaker(PRINCESS_SAKUNO, BOX_CLOSEABLE, 1)
if not sm.sendAskAccept2("#face0#He has prepared an altar deep in the mines of the El Nath Mountains. He prepares a ritual, certainly something dangerous. Do you think you can stop him?"):
    sm.dispose()
you("Are you kidding? I was made to stop that chump!", True)
sakuno("#face0#Go to #b#m211041700##k in the El Nath Mountains and speak with #b#p9130145##k. Make sure your personal feelings don't get in the way of doing what is right.")
you("...I'll say it again. I have no personal feelings in this matter.")
sm.setQuestEx(QUEST_ALERT, "qid", str(parentID))
sm.startQuest(parentID)
sm.dispose()
