# Matilda (9201450), Henesys: her v265 shop was priced in a point currency v271 doesn't have, so she sells nothing.
line = sm.getRandomNpcDefaultLine(parentID)
sm.setSpeakerID(parentID)
sm.sendSayOkay(line if line is not None else "I'm Matilda. I have nothing for sale right now.")
sm.dispose()
