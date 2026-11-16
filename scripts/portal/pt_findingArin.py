# Forest of Peace : Aurora High Forest 2 (302040200), west: Omen's Call, your own copy during Arin About
ARIN_ABOUT = 32644
OMENS_CALL = 302040500

if sm.hasQuest(ARIN_ABOUT):
    sm.warpInstanceIn(OMENS_CALL, 0)
else:
    sm.warp(OMENS_CALL, 0)
sm.dispose()
