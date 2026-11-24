# Every Magnus fight map (Easy, Normal, Hard) returns to Heliseum Heights Entry (Map.wz forcedReturn 401060000)
response = sm.sendAskYesNo("Are you sure you want to leave?")

if response:
    sm.warpInstanceOut(401060000)
