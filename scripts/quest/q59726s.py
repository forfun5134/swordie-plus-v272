# 59726 [Stellar Detectives] A Totally Ordinary Cave - start: the party finds PULSAR's hideout. Two scene maps:
# 867111027 (the cave entrance) then 867111029 (PULSAR's spaceship, which clears the quest). As on GMS.
execfile("scripts/quest/_stellar.py")

if readNextPage():
    sm.startQuest(parentID)
    startScene(867111027)
sm.dispose()
