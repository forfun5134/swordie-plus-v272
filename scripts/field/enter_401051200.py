# Victor's Workshop (401051200): while [Heliseum] Melancholy Victor (38852) is open the guardian-key search starts with a few
# thoughts about the stronger creations inside.
execfile("scripts/quest/_heliseum_nova.py")

MELANCHOLY_VICTOR = 38852
VICTOR = 8880006
VICTOR_X = 1350
VICTOR_Y = -1380

if sm.hasQuest(MELANCHOLY_VICTOR) and not sm.isComplete(MELANCHOLY_VICTOR):
    thought("#fc0xFFbfbfbf#(All right, where's that key?)")
    thought("...! ")
    thought("#fc0xFFbfbfbf#(Didn't see those guys coming.)")
    thought("#fc0xFFbfbfbf#(They look bigger and stronger than the others.)")
    thought("#fc0xFFbfbfbf#(Guess I'll just have to hit them harder!)")
if not sm.hasMobsInField(sm.getFieldID(), VICTOR):
    sm.spawnMob(VICTOR, VICTOR_X, VICTOR_Y, False)
sm.dispose()
