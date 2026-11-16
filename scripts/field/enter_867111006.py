# Henesys (867111006) - Garbage in the Wind scene, Chase hands the litter to Mrs. Ming Ming
execfile("scripts/quest/_stellar.py")

MRS_MING_MING = 1012106
GARBAGE_IN_THE_WIND = 59708
LITTER = 4034895
CLEAR_EXP = 275400
CLEAR_DELAY_MS = 4200

if not sm.hasQuest(GARBAGE_IN_THE_WIND):
    sm.dispose()
sm.lockInGameUI(True, False)
sm.hideUser(True)
hero = sm.sendNpcController(CHASE, 4957, -66)
sm.showNpcSpecialActionByObjectId(hero, "summon", 0)
sm.sendDelay(SCENE_BEAT_MS)
scene(CHASE, "Here Mrs. Ming Ming, I collected 10 pieces of litter!", True)
scene(MRS_MING_MING, "Oh! Thank you, dear. Actually, I have something to tell you.")
scene(CHASE, "Did you locate Toots? Where did the bad guys take him? Lemme at em!")
scene(MRS_MING_MING, "Well, I'm afraid no one's seen a frog around town...")
scene(CHASE, "Tutu... wasn't here?")
scene(CHASE, "I... (sniffs) I guess I'll look somewhere else...")
scene(MRS_MING_MING, "Wait! I wasn't done, dear. I spoke with Maya, and she says she met someone who lost a turtle. I know that's not what you're looking for, but maybe it's related?")
scene(CHASE, "A turtle? Well, it's a lead. Detective Chase will interrogate the witness!")
scene(MRS_MING_MING, "I also heard something about a person in Perion selling rare animals.")
scene(CHASE, "Rare animals? Giant, mystical frogs are rare! I'll make a note to investigate this...")
scene(CHASE, "Thanks Mrs. Ming Ming! I think this information will really help my case.")
scene(MRS_MING_MING, "You're welcome, sweetie. I hope you find your friend.")
sm.sendDelay(SCENE_BEAT_MS)
scene(PLAYER, "More of the diary pages must have been restored by now. I should check!", True)
sm.sendDelay(SCENE_BEAT_MS)
sm.consumeItem(LITTER, sm.getQuantityOfItem(LITTER))
sm.completeQuestNoCheck(GARBAGE_IN_THE_WIND)
sm.setQuestEx(CASE_PROGRESS, "9", "1")
sm.showClearStageExpWindow(CLEAR_EXP)
sm.sendDelay(CLEAR_DELAY_MS)
sm.hideUser(False)
sm.lockInGameUI(False, True)
sm.sendNpcController(hero, False)
sm.warp(returnMapOf(LEAFRE_FOREST_MAP))
sm.dispose()
