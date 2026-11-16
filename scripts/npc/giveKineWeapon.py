JAY = 1531001
PAW_CHESS_PIECE = 1353200
PSY_LIMITER = 1262000
sm.setSpeakerType(3)
sm.setParam(36)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(JAY)
if sm.sendAskYesNo("You lost your gear? Ugh, dude! Don't trash my stuff! It takes time to hack those things together. Here, I have backups of your lost primary and secondary weapons, but only the basic models. TRY to respect these, hmm?"):
    missing = [i for i in (PSY_LIMITER, PAW_CHESS_PIECE) if not sm.hasItem(i)]
    if not missing:
        sm.sendSayOkay("Hey, you playing a trick on me? You already have your gear. Either you equipped it and forgot about it, or it's in your Equip tab.")
    elif all(sm.canHold(i) for i in missing):
        for i in missing:
            sm.giveItem(i)
    else:
        sm.sendSayOkay("Please make more space in your Equip inventory.")
sm.dispose()
