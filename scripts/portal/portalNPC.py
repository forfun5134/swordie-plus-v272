AUDIENCE_ROOM_CORRIDOR = 211070000
VON_LEON = 8
STATUE = 2161005

if sm.getFieldID() == AUDIENCE_ROOM_CORRIDOR:
    sm.openBossUi(VON_LEON)
    sm.dispose()
else:
    sm.openNpc(STATUE)
