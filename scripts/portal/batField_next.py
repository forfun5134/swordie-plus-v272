# Forest of Peace : Forest of Peace Bat Flock 1-2 (302030200, 302030300), next00
NEXT_STAGE = {
    302030200: 302030300,
    302030300: 302030400,
}

if not sm.hasMobsInField():
    sm.warp(NEXT_STAGE[sm.getFieldID()], 0)
sm.dispose()
