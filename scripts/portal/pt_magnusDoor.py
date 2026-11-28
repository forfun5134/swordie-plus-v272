#Magnus' soul will always stay alive for some reason
# Every Magnus fight map (Easy, Normal, Hard) returns to Heliseum Heights Entry (Map.wz forcedReturn 401060000)
response = sm.sendAskYesNo("Are you sure you want to leave?")
if response:
    if sm.getFieldID() == 940100200: #V Job
        sm.warpInstanceOut(450000010)
    else:
        sm.warpInstanceOut(401060000)
