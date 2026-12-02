# 65437 [Home] Baristas Wanted: Amy (cafe). Quest.wz v272 Check; placeholder lines (QuestInfo text) as GMS's scene isn't known.
execfile("scripts/quest/_homeEpisode.py")
episode_end(65437, 9401150, "#b(Placeholder: GMS's lines for this scene aren't known.)#k\r\nYou posted Amy's flyer in Henesys and Kerning City. Amy nervously waits to hear back from prospective employees.", [])
if sm.hasQuestCompleted(65437) and sm.hasItem(2631793):
    sm.consumeItem(2631793, sm.getQuantityOfItem(2631793))
sm.dispose()
