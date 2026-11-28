# Fort Asura Interior (874000018): the walk out of the fallen fortress after the rescue. The scene portals along
# the way (pt0 to pt3) show the soldiers' thanks; the exit (exit_874000018) leads to Kenshin and Yukimura.
execfile("scripts/quest/_asura.py")

if not sm.hasQuestCompleted(WARS_END) or sm.hasQuest(CHAOS_AND_REASON) or sm.hasQuestCompleted(CHAOS_AND_REASON):
    sm.warp(SAKUNOS_CAMP)
    sm.dispose()

sm.progressMessageFont(3, 20, 15, 0, "Head west, out of Fort Asura.")
sm.dispose()
