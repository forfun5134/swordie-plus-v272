# [Mushroom Shrine Tales] A Heaping Helping Of Mesos
execfile("scripts/quest/_dialogue.py")

IBARAKI = 9111002
IBARAKI_TALK = 9112041
GUARDIAN_S_CAVE = 800023008
DEFAULT_BRIBE = 50000
MIN_BRIBE = 1
MAX_BRIBE = 100000


def ibaraki(text, first=False):
    boxSpeaker(IBARAKI, BOX, 1)
    if first:
        sm.sendNext(text)
    else:
        sm.sendSay(text)


def you(text):
    setSpeaker(SPEAKER_BOX, 0, BOX_FLIP, 1)
    sm.sendSay(text)


ibaraki("#face1##h0#, let's try Plan B! Bribing him with money!", True)
you("Uh... Sure, go for it!")
ibaraki("#face2#Great! Hand me the Mesos.")
you("...What? My Mesos?")
ibaraki("#face2#Of course! Yokai don't have any Human money.")
you("...You said you're a Yokai with a job.")
ibaraki("#face2#That's not important right now! We've got to save what's-his-face!")
you("........")
setSpeaker(SPEAKER_NPC, IBARAKI_TALK, 0, 0)
bribe = sm.sendAskNumber("How much will you give Ibaraki? ", DEFAULT_BRIBE, MIN_BRIBE, MAX_BRIBE)
if sm.getMesos() < bribe:
    sm.dispose()
ibaraki("#face1#Woah. You must be loaded!", True)
ibaraki("#face1#(Whistles) I don't care if you've sworn off all worldly possessions, that kinda cash would draw anyone's attention.")
sm.deductMesos(bribe)
sm.completeQuestNoCheck(parentID)
sm.warp(GUARDIAN_S_CAVE)
sm.dispose()
