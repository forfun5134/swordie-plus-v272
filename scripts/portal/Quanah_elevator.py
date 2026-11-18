# Quanah : Main Hall (693100002) - the elevator to Libae's Laboratory, Dongheon, the Inspector General's Office and the Healing Tree Infirmary
LIBAES_LABORATORY = 693100003
DONGHEON = 693100004
INSPECTOR_GENERALS_OFFICE = 693100005
FLOOR_ENTRANCE_PORTAL = 1
OFFICE_SPAWN_PORTAL = 0
ELEVATOR_SPEAKER = 8
MENU_PARAM = 16
YES_NO_PARAM = 2
TO_LABORATORY = 0
TO_DONGHEON = 1
TO_OFFICE = 2
TO_INFIRMARY = 3

sm.setSpeakerType(ELEVATOR_SPEAKER)
sm.setParam(MENU_PARAM)
selection = sm.sendNext("Elevator operational. Select a destination.\r\n"
                        "#b#L0#Libae's Laboratory#l \r\n"
                        "#b#L1#Dongheon#l \r\n"
                        "#b#L2#Inspector General's Office#l \r\n"
                        "#b#L3#Healing Tree Infirmary#l")
if selection == TO_LABORATORY:
    sm.warp(LIBAES_LABORATORY, FLOOR_ENTRANCE_PORTAL)
elif selection == TO_DONGHEON:
    sm.warp(DONGHEON, FLOOR_ENTRANCE_PORTAL)
elif selection == TO_OFFICE:
    sm.warp(INSPECTOR_GENERALS_OFFICE, OFFICE_SPAWN_PORTAL)
elif selection == TO_INFIRMARY:
    sm.setParam(YES_NO_PARAM)
    if sm.sendAskYesNo("Enter Healing Tree Infirmary? "):
        sm.systemMessage("You have no remaining usage time.")
sm.dispose()
