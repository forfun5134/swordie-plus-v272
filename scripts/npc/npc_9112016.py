# Genkou (9112016) in the Forest of Oblivion: the battle for Takeno Konoko
GENKOU = 9112016
GENKOU_ARENA = 800025100
PARAM_2 = 2

sm.setSpeakerType(4)
sm.setSpeakerID(GENKOU)
sm.setParam(PARAM_2)
if sm.sendAskYesNo("You must dispel the darkness surrounding Takeno Konoko!\r\n(The battle with Genkou will begin if you accept.)"):
    sm.warpInstanceIn(GENKOU_ARENA, 0)
sm.dispose()
