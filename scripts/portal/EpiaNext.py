# Secret Corridor (921140000), the far end - [Lion King's Castle] Is There Any Hope? (3178)
# Queen Ifia (the escorted monster, 9300295) must still be alive to go on to the Lion King (921140001).
IFIA_ESCORT = 9300295

if sm.hasInstanceProperty("ifiaTrueCurse"):
    ifia = sm.getField().getLifeByTemplateId(IFIA_ESCORT)
    if not sm.hasQuest(1560) or sm.hasItem(4037276) or ifia is None or not ifia.isAlive():
        sm.warpInstanceOut(211061001, 0)
    elif ifia.getCurrentDestIndex() > 0 and ifia.isFinishedEscort():
        sm.warp(921140005)
    else:
        sm.chat("Wait for Ifia to reach the end of the Secret Corridor.")
elif sm.hasQuest(3178) and not sm.hasMobsInField(sm.getFieldID(), IFIA_ESCORT):
    sm.chat("Queen Ifia didn't make it... Talk to her on the Roof of the Fifth Tower to try again.")
    sm.warpInstanceOut(211061001, 0)
else:
    sm.warpInstanceIn(921140001, 0)
sm.dispose()
