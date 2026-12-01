# [Stone Colossus] Sudden Earthquake (Kupo's ride). GMS 272.3 capture Stone-Colossus-03 (2026-11-24): Kupo's question;
# yes sets record 31356 "on" and takes you to the ride scene (Hidden Street: Stone Colossus 924030005), which starts the
# quest at its end. What "no" does isn't captured.
KUPO = 2210002
RIDE = 924030005

sm.setSpeakerType(4)
sm.setSpeakerID(KUPO)
if sm.sendAskYesNo("We have enough fuel now, thanks to you! Let's get going! Your pal with motion sickness went ahead, "
                   "we'll pass by them soon. "):
    sm.setQRValue(31356, "on", False)
    sm.warp(RIDE)
sm.dispose()
