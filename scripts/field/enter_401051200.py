# Victor's Workshop (401051200): while [Heliseum] Melancholy Victor (38852) is open the guardian-key search starts with a few
# thoughts about the stronger creations inside.
execfile("scripts/quest/_heliseum_nova.py")

MELANCHOLY_VICTOR = 38852

if sm.hasQuest(MELANCHOLY_VICTOR) and not sm.isComplete(MELANCHOLY_VICTOR):
    thought("#fc0xFFbfbfbf#(All right, where's that key?)")
    thought("...! ")
    thought("#fc0xFFbfbfbf#(Didn't see those guys coming.)")
    thought("#fc0xFFbfbfbf#(They look bigger and stronger than the others.)")
    thought("#fc0xFFbfbfbf#(Guess I'll just have to hit them harder!)")
sm.dispose()
