# Audrey (9201135)

# Trend Zone Metropolis (550000000), Boat Quay Town (541000000) and Kampung Village (551000000) are not in the v272 data
maps = [540000000]
currentMap = sm.getFieldID()
if currentMap in maps:
    maps.remove(currentMap)

if not maps:
    sm.dispose()
destString = "Where would you like to go?\r\n"
for index, option in enumerate(maps):
    destString += "#L"+ str(index) + "##m" + str(option) + "##l\r\n"
destination = sm.sendNext(destString)
sm.warp(maps[destination])