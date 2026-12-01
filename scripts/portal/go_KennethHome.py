# The square's goKenneth portal: Kenneth's House (871000001). During [Home] A Brand New Home (64605) GMS takes you to
# the visit instead (871000014, field/enter_871000014) and sets the quest's chk=1 first (GMS 272.3 packet capture
# 2026-11-21, recording-03).
BRAND_NEW_HOME = 64605
if sm.hasQuest(BRAND_NEW_HOME):
    sm.setQRValue(BRAND_NEW_HOME, "chk", "1")
    sm.warp(871000014, 0)
else:
    sm.warp(871000001, 1)
sm.dispose()
