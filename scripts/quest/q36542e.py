# 36542 [Dark Sea] Carved in the Heart
BOX_CLOSEABLE = 36
BRIGHTON = 2580035
BRIGHTON_3007153 = 3007153
EREVE_MAGICAL_PRISON = 993218061

sm.setSpeakerType(3)
sm.setParam(BOX_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(BRIGHTON)
sm.sendNext("#face0#There you are. I'm ready to get this over with, if you are.")
sm.sendSay("#face0#I have to say...#bOz#k should be proud of her work here. I heard that she spared no effort on the seals, and consulted with every magician she could, but the spells here are even more formidable than I expected.")
sm.sendSay("#face0#Though, I wonder who came with up with some these designs. Look here--this seal makes it so that Grendel can only hear people standing in this room, and can only talk to them if they know the right password... They must be terrified that he'll influence his guards, like Will influenced him.")
sm.sendSay("#face0#I suppose the knights aren't willing to take any chances after Will escaped...but I wonder how many of them know what it's like to be in solitary confinement.")
sm.setSpeakerType(4)
sm.setSpeakerID(BRIGHTON_3007153)
if not sm.sendAskYesNo("#face0#Ah... There's no point putting off the inevitable, and I'd rather not strain Edea's patience. Shall we?\r\n\r\n#b(*Accept to open the magical prison.)"):
    sm.dispose()
sm.warp(EREVE_MAGICAL_PRISON)
sm.dispose()
