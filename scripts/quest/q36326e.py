# 36326 Rondo's Hat - end (Rondo, Six Path Crossway). The hat comes from the bush on the scene map (npc/bush_talk.py).
OLD_WISCONSIN = 4036848

sm.setSpeakerID(1541007)
if not sm.hasItem(OLD_WISCONSIN):
    sm.sendSayOkay("My hat...")
    sm.dispose()
sm.sendNext("That's it! That's my hat! Phew... Thank you.")
sm.sendSay("...You didn't see anything, did you? Under the hat, I mean.")
if sm.completeQuest(parentID):
    sm.consumeItem(OLD_WISCONSIN, 1)
    sm.sendSayOkay("Good. Let's keep it that way.")
sm.dispose()
