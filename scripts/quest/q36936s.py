# The Black Scroll (36936, Aran), start - Mr. Do (2090004), Mu Lung. The v271 version of 21742 (see q21742s.py), with
# its own items: Mr. Do hands over the Hanging Scroll (4220200, "given to you by the Black Wing Shadow Warrior"), which
# the quest is handed in with (Check.img) and nothing else gives. The quest has no start lines in Quest.wz.
SCROLL = 4220200
if not sm.hasQuest(parentID) and not sm.hasQuestCompleted(parentID):
    if not sm.canHold(SCROLL):
        sm.setSpeakerID(2090004)
        sm.sendSayOkay("Please make some room in your Etc inventory first.")
    elif sm.questStartDialogue(parentID, 2090004) and not sm.hasItem(SCROLL):
        sm.giveItem(SCROLL)
sm.dispose()
