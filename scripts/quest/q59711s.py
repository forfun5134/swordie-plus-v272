# 59711 [Stellar Detectives] A Slow-Speed Chase - start: Hayato and Kanna in Momijigaoka (867111008 to 867111011)
execfile("scripts/quest/_stellar.py")

chase("That's the end of this entry... What happened next?", True)
if readNextPage():
    sm.startQuest(parentID)
    startScene(867111008)
sm.dispose()
