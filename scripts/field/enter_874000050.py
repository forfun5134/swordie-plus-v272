# Sakuno's camp (874000050): where The Asura Crisis's scene chain lands after Fort Asura. Picks up whatever the
# chain left open (an unfinished duel, a scene lost to a disconnect) and ends 65538 Chaos and Reason with Haruaki.
execfile("scripts/quest/_asura.py")

rescued = sm.getQRValueByKey(ASURA_RECORD, "rescue") == "1"
if sm.hasQuest(WARS_END) and not sm.hasQuestCompleted(WARS_END):
    if ask(HARUAKI, "#rAkechi Mitsuhide#k still bars the way to the princess. Shall I send you back to the altar?"):
        sm.warpInstanceIn(MITSUHIDE_DUEL, 0)
elif sm.hasQuestCompleted(WARS_END) and not rescued:
    sm.warp(RESCUE_SCENE)  # the duel was won but the scene after it never played (a disconnect)
elif rescued and not sm.hasQuest(CHAOS_AND_REASON) and not sm.hasQuestCompleted(CHAOS_AND_REASON):
    sm.warp(ESCAPE_RUN, 0)  # the walk out of the fortress was cut short
elif sm.hasQuest(CHAOS_AND_REASON):
    say(HARUAKI, "Ahh, there you are, #h0#. A little medical treatment, and you already look much better.", True)
    sm.completeQuest(CHAOS_AND_REASON)  # Haruaki's Crisis Averted (q65539s) follows
sm.dispose()
