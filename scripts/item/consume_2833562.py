# Quanah Crystal (2833562) - adds to the Quanah Crystals kept for Hologram Equipment enhancement
MAPLE_ADMINISTRATOR = 9010000
QUANAH_CRYSTAL = 2833562
QUANAH_CRYSTALS = 506455
CRYSTALS_PER_ITEM = 1

held = sm.getQuantityOfItem(QUANAH_CRYSTAL)
sm.setSpeakerType(3)
sm.setParam(4)
sm.setInnerOverrideSpeakerTemplateID(MAPLE_ADMINISTRATOR)
used = sm.sendAskNumber("You currently have #b%d#k of the #i2833562:# #b#t2833562:##k item.\r\nHow many would you like to use?" % held, held, 1, held)
kept = sm.getQuestEx(QUANAH_CRYSTALS, "mapaefrag")
total = (int(kept) if kept else 0) + used * CRYSTALS_PER_ITEM
sm.setQuestEx(QUANAH_CRYSTALS, "mapaefrag", str(total))
chr.consumeItem(QUANAH_CRYSTAL, used, False)
sm.systemMessage("Quanah Crystal x%d used. (Total Owned: %d)" % (used, total))
sm.showQuestItemEffect(QUANAH_CRYSTAL, -used)
sm.dispose()
