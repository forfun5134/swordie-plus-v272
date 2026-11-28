# 65511 [The Asura Crisis] Ambush the Oda - start (Ayame): she opens the passage to a Hidden Mana Shrine
execfile("scripts/quest/_asura.py")

say(AYAME, "All right, get ready because I'm opening the portal now! Teach those Oda jerks a lesson!", True)
sm.startQuest(parentID)
sm.warpInstanceIn(HIDDEN_MANA_SHRINE, 0)
sm.dispose()
