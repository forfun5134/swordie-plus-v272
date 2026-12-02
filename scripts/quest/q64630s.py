# 64630 [Home] A Mission of Last Resort: Little Richie: the Slimes, fought in Home : Gold Beach Resort (871000021, HomeEpisodes; count inferred). Quest.wz v272 Check; placeholder lines (QuestInfo text) as GMS's scene isn't known.
execfile("scripts/quest/_homeEpisode.py")
episode_start(64630, 1082002, "#b(Placeholder: GMS's lines for this scene aren't known.)#k\r\nGold Richie asked you to defeat Slimes menacing the beach so that Lil Willy and Teeny Jenny can roam around freely.")
if sm.hasQuest(64630) and sm.getQRValue(64630, "chk") != "1":
    sm.warp(871000021, 0)
sm.dispose()
