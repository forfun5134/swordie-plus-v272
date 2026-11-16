# Quanah Proving Fields: each level (Basic, Intermediate, Advanced) is three sections 300 map ids apart, played in a
# copy of your own on one 30-minute clock (Map.wz Map6 693106101-693108501). Shared by the QuanahTraining_* and
# Training_*Stage portal scripts (execfile).
BASIC = 693106101
INTERMEDIATE = 693107001
ADVANCED = 693107901
SECTION_STEP = 300
TIME_LIMIT_SEC = 1800


def enterLevel(firstSection):
    sm.warpInstanceIn(firstSection)
    sm.setInstanceTime(TIME_LIMIT_SEC)


def moveSection(sections):
    sm.warp(sm.getFieldID() + sections * SECTION_STEP)
