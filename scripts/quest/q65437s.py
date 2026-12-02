# 65437 [Home] Baristas Wanted: Amy (cafe); the Cafe Hiring Flyer used in Henesys and Kerning City (consume_2631793) sets chk1 / chk2. Quest.wz v272 Check; placeholder lines (QuestInfo text) as GMS's scene isn't known.
execfile("scripts/quest/_homeEpisode.py")
episode_start(65437, 9401150, "#b(Placeholder: GMS's lines for this scene aren't known.)#k\r\nAmy is looking for an experienced barista for her new cafe and asks you to post a hiring flyer in Henesys and Kerning City. It seems she's serious about this.")
if sm.hasQuest(65437) and not sm.hasItem(2631793):
    sm.giveItem(2631793)
sm.dispose()
