# Field script of every stage but the last of a Pantheon battleground (maps 400050100-400050909). Nothing runs on
# load here: the Specters come from field/enter_warZone0_*.py, and beating them opens the exit
# (portal/finish_warZone0.py), which goes on to the next stage.
sm.dispose()
