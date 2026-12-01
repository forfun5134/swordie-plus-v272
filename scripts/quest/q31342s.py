# [Stone Colossus] Wanderin' the Colossus. GMS 272.3 capture Stone-Colossus-03 (2026-11-24): Chino's question; yes
# takes you to the elevator scene (Hidden Street: Stone Colossus 924030002), which starts the quest at its end. What
# "no" does isn't captured.
CHINO = 2210004
ELEVATOR = 924030002

sm.setSpeakerType(4)
sm.setSpeakerID(CHINO)
if sm.sendAskYesNo("Okay, all set? We're going to ride the elevator up the side of the Stone Colossus, so hang on tight. "
                   "Don't be nervous--we'll okay, I think."):
    sm.warp(ELEVATOR)
sm.dispose()
