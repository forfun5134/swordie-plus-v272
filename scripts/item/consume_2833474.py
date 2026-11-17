# Silver Entry Pass (2833474) - kept by Quanah's Protector General for the boss missions
PROTECTOR_GENERAL = 9201893
SILVER_ENTRY_PASS = 2833474
ENTRY_PASSES = 61768

held = sm.getQuantityOfItem(SILVER_ENTRY_PASS)
sm.setSpeakerType(3)
sm.setParam(4)
sm.setInnerOverrideSpeakerTemplateID(PROTECTOR_GENERAL)
used = sm.sendAskNumber("You currently have #b%d#k of the #i2833474:# #b#t2833474:##k item.\r\nHow many entry passes do you want to use?" % held, held, 1, held)
used = sm.consumeItem(SILVER_ENTRY_PASS, used)
if used == 0:
    sm.dispose()
kept = sm.getQuestEx(ENTRY_PASSES, "silverCnt")
total = (int(kept) if kept else 0) + used
sm.setQuestEx(ENTRY_PASSES, "silverCnt", str(total))
sm.systemMessage("Used Silver Entry Pass x%d. (Total: %d)" % (used, total))
sm.dispose()
