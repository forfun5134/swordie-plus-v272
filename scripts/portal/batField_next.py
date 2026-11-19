# Forest of Peace : Forest of Peace Bat Flock 1-2 (302030200, 302030300), next00
NEXT_STAGE = {
    302030200: 302030300,
    302030300: 302030400,
}

next_stage = NEXT_STAGE.get(sm.getFieldID())
if next_stage is None:
    pass  # the character left the stage before this portal script ran
elif not sm.hasMobsInField():
    sm.warp(next_stage, 0)
sm.dispose()
