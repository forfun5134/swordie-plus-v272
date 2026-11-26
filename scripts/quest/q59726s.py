# 59726 [Stellar Detectives] A Totally Ordinary Cave - start: the party finds PULSAR's hideout. Two scene maps:
# 867111027 (the cave entrance) then 867111029 (PULSAR's spaceship, which clears the quest).
# GMS playthrough (Jaqdaw, "Stellar Detective 4"), 10:35 to 11:43.
execfile("scripts/quest/_stellar.py")

if readNextPage():
    sm.startQuest(parentID)
    startScene(867111027)
sm.dispose()
