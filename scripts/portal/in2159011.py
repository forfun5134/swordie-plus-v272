# 931000001
sm.setSpeakerID(2159011)

# Jun, Ulrika and Fattie hide in this map (no Cutie in v271)
if not ("exp1=1" in sm.getQRValue(23007) and "exp2=1" in sm.getQRValue(23007) and "exp4=1" in sm.getQRValue(23007)):
	sm.sendSayOkay("#bFind your hiding friends before continuing.#k")
	sm.dispose()

else:
    if sm.sendAskYesNo("#fc0xFFbfbfbf#(Hm? There's a little cave behind these bushes. Should I take a peek?)"):
        sm.warp(931000010, 0)
    else:
        sm.sendSayOkay("#b(Even Von wouldn't hide here, right?)#k")
