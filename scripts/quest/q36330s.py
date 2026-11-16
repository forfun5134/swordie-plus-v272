# 36330 Signs of Suspicion - start
PARAM_4 = 4
MAPLE_ADMINISTRATOR = 2007
SUSPICIOUS_ADVENTURER = 36331
TESS_S_PAST = 36332
RESONANCE_OF_THE_MYSTERIOUS_VOICE = 36333

sm.setSpeakerType(3)
sm.setParam(PARAM_4)
sm.setInnerOverrideSpeakerTemplateID(MAPLE_ADMINISTRATOR)
if not sm.sendAskYesNo("You already played this story.\r\nDo you want to skip it?\r\n\r\n#r* If you select Yes, the tutorial quest will be completed without watching the story, and you can do the 4th Job Advancement quest through the Job Instructor."):
    sm.dispose()
sm.completeQuestNoCheck(parentID)
sm.completeQuestNoCheck(SUSPICIOUS_ADVENTURER)
sm.completeQuestNoCheck(TESS_S_PAST)
sm.completeQuestNoCheck(RESONANCE_OF_THE_MYSTERIOUS_VOICE)
sm.dispose()
