# Honnou-ji (874000012), the flashback's title card: "Honnou-ji, The Past", then the hall (874000014).
execfile("scripts/quest/_asura.py")

if not sm.hasQuest(ODAS_AWAKENING):
    sm.warp(SAKUNOS_CAMP)
    sm.dispose()

scene_open()
scene_reveal()
caption("Honnou-ji, The Past")
sm.sendDelay(3500)
scene_close([], HONNOUJI_HALL_SCENE)
sm.dispose()
