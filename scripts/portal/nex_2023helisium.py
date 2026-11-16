NEXT = {
    993167510: (993167520, 0),
    993167560: (993167570, 0),
    993167570: (993167580, 0),
    993167580: (401010100, 1),
    993167590: (993167600, 0),
    993167600: (401030600, 2),
}
fieldID = sm.getFieldID()
if fieldID == 993167520:
    if chr.getField().getMobs().size() == 0:
        sm.warp(401000001, 0)
    else:
        sm.chat("Clear out all the enemies first.")
elif fieldID in NEXT:
    sm.warp(NEXT[fieldID][0], NEXT[fieldID][1])
sm.dispose()
