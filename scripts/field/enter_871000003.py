# Amy's First Cafe (871000003) onUserEnter. The only Querencia map whose Map.wz bgm is "bgmEvent.img/dolphin_night"
# (every other cafe version, 871000084-871000090, plays BgmWz2/myHome_village), and entering it froze the client until
# it crashed with no packet flood from the server. Playing the village music on entry fixed it (Sena, 2026-12-01).
# GMS's own enter script for this map isn't captured, so which track GMS plays here is inferred from the other cafes.
sm.changeBGM("BgmWz2/myHome_village", 0, 0)
sm.dispose()
