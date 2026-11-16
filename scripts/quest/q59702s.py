# 59702 [Stellar Detectives] A Mysterious Past - start
execfile("scripts/quest/_stellar.py")

chase("Grendel the Really Old said I just have to open to the page I want to fill in... Here I go!", True)
if readDiary():
    sm.startQuest(parentID)
    startScene(867111000)
sm.dispose()
