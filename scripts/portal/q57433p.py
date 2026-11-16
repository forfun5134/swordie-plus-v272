# El Nath (211000000, in99): the portal near Alcaster for Touch of Oda 1 (Hayato 57133) and Fact or Fiction
# (Kanna 57433): a hidden place where Oda's men are working with the Black Wings. From there (807050100 / 807051100,
# out00): back to El Nath.
if sm.getFieldID() == 211000000:
    if sm.hasQuest(57133):
        sm.warpInstanceIn(807050100, 0)
    elif sm.hasQuest(57433):
        sm.warpInstanceIn(807051100, 0)
    else:
        sm.chat("There is nothing to see here.")
else:
    sm.warpInstanceOut(211000000, 11)
sm.dispose()
