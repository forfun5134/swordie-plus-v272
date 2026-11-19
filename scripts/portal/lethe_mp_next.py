NEXT = {993299750: 993299760, 993299760: 993299770}
TOWER_TOP = 993299770
WARDEN_ROOM = 993299708
WARDEN_OF_THE_TOWER = 37227

fid = chr.getFieldID()
if not sm.hasMobsInField():
    if fid == TOWER_TOP:
        sm.setQuestEx(WARDEN_OF_THE_TOWER, "mp", "end")
        sm.warpInstanceOut(WARDEN_ROOM, 0)
    elif fid in NEXT:
        sm.warp(NEXT[fid], 0)
