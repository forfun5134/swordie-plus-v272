# Gardin, Azwan Obelisk.
if sm.getFieldID() == 262010000 and sm.hasQuest(1578) and not sm.hasItem(4037278):
    if sm.sendNext("#b#L0##m926200011##l") == 0:
        sm.warpInstanceIn(926200011, 0)
else:
    line = sm.getRandomNpcDefaultLine(parentID)
    if line is not None:
        sm.sendSayOkay(line)
