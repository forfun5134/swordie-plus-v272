# Akechi's Ritual Altar: leave the fight. Also run by the fight maps' exit portals (AkechiOut, pt_akechiOut).
# Out to the map's return map, the Ritual Altar (874004000), whose exit portal leads on, as in GMS.
others = [c for c in sm.getField().getChars() if c.getId() != chr.getId()]
if not sm.hasMobsInField():
    question = "Would you like to leave?"
elif others:
    question = "Would you like to leave the fight? Your party will continue without you."
else:
    question = "Would you like to leave the fight? The fight will be lost."
if sm.sendAskYesNo(question):
    sm.warpInstanceOut(sm.getField().getInfo().getReturnMap())
sm.dispose()
