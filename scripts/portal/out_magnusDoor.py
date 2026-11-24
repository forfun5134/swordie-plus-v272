# Every Magnus fight map (Easy, Normal, Hard) returns to Heliseum Heights Entry (Map.wz forcedReturn 401060000)
response = sm.sendAskYesNo("Are you sure you want to leave?")

if response:
    if sm.getFieldID() == 940100200:
        sm.warpInstanceOut(401000001)
    else:
        sm.warpInstanceOut(401060000)
