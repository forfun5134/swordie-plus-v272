HILLAS_TOWER_QUEST = 1576
SILENT_TOWER_ENTRANCE = 926200008
MEDINA = 2183001
HILLA_TOWER_ENTRANCE = 262030000
SCOUT_PARAM = 2
HILLA_MIN_LEVEL = 120

sm.setSpeakerType(8)
if sm.hasQuest(HILLAS_TOWER_QUEST):
    sm.setParam(SCOUT_PARAM)
    if sm.sendAskYesNo("#bHead to Hilla's Tower to scout the area.\r\n\r\n#e#r(Select 'No' to move to the Hilla boss fight)"):
        sm.warp(SILENT_TOWER_ENTRANCE)
    elif chr.getLevel() < HILLA_MIN_LEVEL:
        sm.sendSayOkay("Hilla might be too strong for you. Come back when you're level 120 or higher.")
    else:
        sm.warp(HILLA_TOWER_ENTRANCE)
else:
    sm.setSpeakerType(4)
    sm.setSpeakerID(MEDINA)
    selection = sm.sendNext("#e<Hilla's Tower>#n\r\n#L0# Go defeat Hilla. (Lv. 85+)#l")
    if chr.getLevel() < HILLA_MIN_LEVEL:
        sm.sendSayOkay("Hilla might be too strong for you. Come back when you're level 120 or higher.")
    else:
        sm.warp(HILLA_TOWER_ENTRANCE)
sm.dispose()
