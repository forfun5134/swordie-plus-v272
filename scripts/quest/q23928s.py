# 23928 [Edelstein] Big Sister's Birthday Party 1 (Ulrika, Edelstein). Ulrika sends you to her hideout, where hitting
# the Whipped Cream Machine (reactor edelItem2) gives the Fluffy Whipped Cream. The script was missing.
ULRIKA = 2152009
ULRIKAS_HIDEOUT = 931010020

if sm.questStartDialogue(parentID, ULRIKA):
    sm.warpInstanceIn(ULRIKAS_HIDEOUT, 0)
sm.dispose()
