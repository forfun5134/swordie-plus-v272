# 59734 [Stellar Detectives] The Tiger and the Dragon - start: the next diary page leads to the ISS Pillager (867111036)
# (as on GMS; the scene is in enter_867111036)
execfile("scripts/quest/_stellar.py")

if readNextPage():
    sm.startQuest(parentID)
    startScene(867111036)
sm.dispose()
