# id 1302023 (Jump Pad), field 106030101
SHES_ON_A_BOAT_1 = 30063
DEVICE_FOUND = "clear"

sm.lockInGameUI(True, True)
sm.setSpeakerID(1302023) # Jump Pad
sm.setParam(57)
sm.setColor(1)
sm.sendNext("The device to get up to the Viking's airship is around here somewhere... Aha! Got it!")
if sm.hasQuest(SHES_ON_A_BOAT_1):
    sm.setQRValue(SHES_ON_A_BOAT_1, DEVICE_FOUND, False)
sm.lockInGameUI(False, True)
sm.warp(106030102)
