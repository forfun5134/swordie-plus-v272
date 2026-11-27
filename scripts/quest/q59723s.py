# 59723 [Stellar Detectives] Tiger Trackers - start: the party splits up to search the forest for Lingling's fur (scene
# map 867111024). The quest stays in progress: collect 5 Strange Animal Fur, then q59723e.py finishes it. As on GMS.
execfile("scripts/quest/_stellar.py")

if readNextPage():
    sm.startQuest(parentID)
    startScene(867111024)
sm.dispose()
