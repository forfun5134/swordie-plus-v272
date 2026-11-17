# Moonlight Bamboo Grove : Test of Insight (800024200-800024280)
KAPPA = 9111018
PARAM_5 = 5
NUE = 9111044
NUE_ODD = 9111054
IBARAKI = 9111042
IBARAKI_ODD = 9111052
TENGU = 9111048
IZUNA = 9111047
KAMAITACHI = 9111053
KINO_KONOKO = 9111040
TAKENO_KONOKO = 9111051
TAKENO_KONOKO_ODD = 9111041
KURAMA = 9111046
KUBINASHI = 9111045
YOROZU = 9111049
LEFT = -25
Y = -53
SPACING = 150

STAGES = {
    800024200: ("Sir, you must identify which of your friends look out of place!", (NUE, NUE, NUE, NUE_ODD, NUE), 125),
    800024220: ("Sir, you must identify which of your friends look slightly different than usual!", (IBARAKI, IBARAKI, IBARAKI, IBARAKI_ODD, IBARAKI), 125),
    800024240: ("Let us begin the test.", (NUE, IBARAKI, TENGU, IZUNA, KAMAITACHI), LEFT),
    800024260: ("Sir, you must identify which of your friends look slightly out of place!", (KINO_KONOKO, TAKENO_KONOKO, NUE, KURAMA, KUBINASHI), LEFT),
    800024280: ("Sir, you must identify which of your friends look slightly different than usual!", (YOROZU, IZUNA, TAKENO_KONOKO_ODD, IBARAKI_ODD, KINO_KONOKO), LEFT),
}

row = STAGES.get(sm.getFieldID())
if row is not None:
    line, npcs, x = row
    sm.lockInGameUI(True, False)
    sm.setSpeakerType(3)
    sm.setParam(PARAM_5)
    sm.setInnerOverrideSpeakerTemplateID(KAPPA)
    sm.sendNext(line)
    sm.lockInGameUI(False, True)
    for npc in npcs:
        obj = sm.sendNpcController(npc, x, Y)
        sm.showNpcSpecialActionByObjectId(obj, "summon", 0)
        x += SPACING
sm.dispose()
