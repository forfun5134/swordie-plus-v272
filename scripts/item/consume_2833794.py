# Quanah Crystal Mass (2833794) - adds to the Quanah Crystals kept for Hologram Equipment enhancement
MAPLE_ADMINISTRATOR = 9010000
QUANAH_CRYSTAL_MASS = 2833794
QUANAH_CRYSTALS = 506455
CRYSTALS_PER_ITEM = 10

held = sm.getQuantityOfItem(QUANAH_CRYSTAL_MASS)
sm.setSpeakerType(3)
sm.setParam(4)
sm.setInnerOverrideSpeakerTemplateID(MAPLE_ADMINISTRATOR)
used = sm.sendAskNumber("You currently have #b%d#k of the #i2833794:# #b#t2833794:##k item.\r\nHow many would you like to use?" % held, held, 1, held)
kept = sm.getQuestEx(QUANAH_CRYSTALS, "mapaefrag")
total = (int(kept) if kept else 0) + used * CRYSTALS_PER_ITEM
sm.setQuestEx(QUANAH_CRYSTALS, "mapaefrag", str(total))
chr.consumeItem(QUANAH_CRYSTAL_MASS, used, False)
sm.systemMessage("Quanah Crystal Mass x%d used. (Total Owned: %d)" % (used, total))
sm.showQuestItemEffect(QUANAH_CRYSTAL_MASS, -used)
sm.dispose()
