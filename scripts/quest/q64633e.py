# 64633 [Home] A Gift from Mom and Dad: the Caretaker spot; the Colonial-Style Home Blueprint here, HomeEpisodes unlocks the Colonial parts (MapleStory Wiki: completing this quest). Quest.wz v272 Check; placeholder lines (QuestInfo text) as GMS's scene isn't known.
execfile("scripts/quest/_homeEpisode.py")
BLUEPRINT = 2630597  # Colonial-Style Home Blueprint: "The twins gave you a #t2630597:#" (QuestInfo 2)
if not sm.canHold(BLUEPRINT):
    sm.chat("Make room in your Use inventory for the twins' gift.")
elif episode_end(64633, 9400930, "#b(Placeholder: GMS's lines for this scene aren't known.)#k\r\nBy the time you arrived, Alvin and Amy's parents had already left the Commerci Trade Center, but it seems they left a gift and letter behind for the twins. Amy was clearly upset, but acted as if nothing was wrong.\r\n\r\nThe twins gave you a #t2630597:#, one of the gifts their parents left for them, in appreciation of your efforts.", []):
    sm.giveItem(BLUEPRINT)
sm.dispose()
