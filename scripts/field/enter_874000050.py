# Sakuno's camp (874000050): a way back into the Mitsuhide duel when the player left it unfinished (65536 War's End
# still open after a timeout or a death).
execfile("scripts/quest/_asura.py")

if sm.hasQuest(WARS_END) and not sm.hasQuestCompleted(WARS_END):
    if ask(HARUAKI, "#rAkechi Mitsuhide#k still bars the way to the princess. Shall I send you back to the altar?"):
        sm.warpInstanceIn(MITSUHIDE_DUEL, 0)
elif sm.hasQuestCompleted(WARS_END) and sm.getQRValueByKey(ASURA_RECORD, "rescue") != "1":
    sm.warp(RESCUE_SCENE)  # the duel was won but the scene after it never played (a disconnect)
sm.dispose()
