# Entrance to the Drill Hall (130020000), portal in02: the Advanced Knighthood trial (36507-36511) leads to the Third Drill Hall
execfile("scripts/quest/_dialogue.py")

THIRD_DRILL_HALL = 993166560
TRIALS = (36507, 36508, 36509, 36510, 36511)

if any(sm.hasQuest(trial) for trial in TRIALS):
    setSpeaker(SPEAKER_BOX, 0, BOX_THOUGHT, 1)
    if sm.sendAskAccept2("A strange energy is drawing me in. Should I enter the #bDrill Hall#k right now?"):
        sm.warp(THIRD_DRILL_HALL, 0)
else:
    sm.chat("The 3rd Drill Hall is closed.")
sm.dispose()
