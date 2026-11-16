SILENT_VALLEY_RETURN = 410007674

if sm.sendAskYesNo("Do you want to forfeit and leave?"):
    sm.warpInstanceOut(SILENT_VALLEY_RETURN, 0)
sm.dispose()
