# Guild Castle lobby doors: the locked-door text and the door count, shared by the GCS portal scripts (execfile).
execfile("scripts/quest/_dialogue.py")

QUEST = 66652
STORY = 66704
LINES = ("Ah, it's no use. *sigh* I should find another door.", "It's not here... It can't be.")


def lockedDoor():
    sm.playSound("Sound/PL_Sound.img/GuildCastle/direction/closed", 100)
    sm.setSpeakerType(SPEAKER_BOX)
    sm.setParam(BOX_FLIP)
    sm.setColor(1)
    sm.sendNext("#fc0xFFbfbfbf#(The door is locked. It won't budge no matter how hard I push.)#k")


def tryDoor():
    lockedDoor()
    tried = sm.getQuestEx(STORY, "door")
    if sm.hasQuest(QUEST) and tried.isdigit() and int(tried) < len(LINES):
        sm.sendSay(LINES[int(tried)])
        sm.setQuestEx(STORY, "door", str(int(tried) + 1))
