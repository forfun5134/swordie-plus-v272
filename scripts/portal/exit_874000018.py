# Fort Asura Interior (874000018) exit00: out of the fortress, where Kenshin notices Shingen is missing
# (enter_874000019). Outside the story it leads back to Sakuno's camp.
execfile("scripts/quest/_asura.py")

if sm.hasQuestCompleted(WARS_END) and not sm.hasQuestCompleted(CHAOS_AND_REASON):
    sm.warp(KENSHIN_SCENE, 0)
else:
    sm.warp(SAKUNOS_CAMP)
sm.dispose()
