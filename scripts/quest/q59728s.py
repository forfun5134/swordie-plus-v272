# 59728 [Stellar Detectives] It's Raining Frogs - start: after Pg. 11 the detectives enter PULSAR's ship and find Tutu,
# then the Tutu clones swarm (scene map 867111033). GMS playthrough (Jaqdaw, "Stellar Detective 4", 12:12 to 15:05).
# The quest stays in progress through the fight and is completed by the scene map.
execfile("scripts/quest/_stellar.py")

if readNextPage():
    sm.startQuest(parentID)
    startScene(867111033)
sm.dispose()
