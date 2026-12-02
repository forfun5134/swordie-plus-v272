# Mu Gong's Test (36939, Aran), start - Mu Gong (2091007). "All you have to do is beat Mu Gong's Shadow in battle":
# Check.img asks for 1 x 8645450, which only lives in 993218190 Mu Lung Dojo (Map.wz; its return map is the back
# alley, 925040000, and its exit is the aran2024Out portal). Mu Gong sends you there, in a copy of your own.
if sm.questStartDialogue(parentID, 2091007):
    sm.warpInstanceIn(993218190, 0)
sm.dispose()
