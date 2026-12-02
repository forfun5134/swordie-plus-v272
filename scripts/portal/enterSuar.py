# Portal enterSuar: the Neglected Park, or a new Protecting Surl attempt after an interruption.
if sm.hasQuest(23127) and not sm.getQuestEx(23127, "kept"):
    execfile("scripts/quest/_protect_surl.py")
    protectSurl()
else:
    sm.warp(931000440, 2)
sm.dispose()
