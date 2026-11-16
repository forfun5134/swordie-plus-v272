# 1574 [Azwan] The Grave Robber's Tunnel
HIDDEN_DOOR = 2184012
GRAVE_ROBBER_FLOOR = 926200005

sm.setSpeakerType(4)
sm.setSpeakerID(HIDDEN_DOOR)
sm.sendNext("#b(I should be able to enter Azwan through this door. Luckily, it seems to be unlocked.) ")
if sm.sendAskAccept2("#b(Open the door and go inside.) \r\n\r\n#e(Once you accept, you'll be moved to the Azwan underground.)"):
    sm.startQuest(parentID)
    sm.warp(GRAVE_ROBBER_FLOOR)
sm.dispose()
