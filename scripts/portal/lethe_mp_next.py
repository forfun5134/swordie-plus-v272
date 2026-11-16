NEXT = {993299750: 993299760, 993299760: 993299770}
TOWER_TOP = 993299770
WARDEN_ROOM = 993299708
WARDEN_OF_THE_TOWER = 37227

if not sm.hasMobsInField():
    if chr.getFieldID() == TOWER_TOP:
        sm.setQuestEx(WARDEN_OF_THE_TOWER, "mp", "end")
        sm.warpInstanceOut(WARDEN_ROOM, 0)
    else:
        sm.warp(NEXT[chr.getFieldID()], 0)
