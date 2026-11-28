# Fort Asura Interior (874000019), a scene map outside the fallen fortress: Haruaki sends the player home and
# Kenshin notices Shingen is missing. Opens 65538 Chaos and Reason, then Shingen's scene (874000020).
execfile("scripts/quest/_asura.py")

if not sm.hasQuestCompleted(WARS_END) or sm.hasQuestCompleted(CHAOS_AND_REASON):
    sm.warp(SAKUNOS_CAMP)
    sm.dispose()

GROUND = 155  # x -654 to 1146
scene_open()
objs = scene_npcs((SANADA_YUKIMURA, -420, GROUND, False), (HARUAKI, -150, GROUND, True),
                  (KENSHIN, -250, GROUND, True))
scene_reveal()

say(HARUAKI, "Hurry and take #h0# back to Momijigaoka.", True)
say(KENSHIN, "Wait a moment. Where did Shingen go?")
say(KENSHIN, "I worry he may have lost his footing on the cliff face thanks to his aging eyes.")
say(SANADA_YUKIMURA, "S-such thing could never happen to master Shingen! He has the eyes of a hawk!")
say(KENSHIN, "Quit babbling and find the general.")

if not sm.hasQuest(CHAOS_AND_REASON):
    sm.startQuestNoCheck(CHAOS_AND_REASON)
scene_close(objs, SHINGEN_SCENE)
sm.dispose()
