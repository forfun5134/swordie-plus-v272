NOVA_SOLDIER = 2400132
HQ_SURROUNDINGS_1 = 993167510
HQ_SURROUNDINGS_2 = 993167520
COMMANDER_BARRACKS = 401000001
TROUBLE_AT_HQ = 38810
BATTLE_KEY = "battle"
NOT_CLEARED = "Clear out all the enemies first."
NEXT = {
    HQ_SURROUNDINGS_1: (HQ_SURROUNDINGS_2, 0),
    993167560: (993167570, 0),
    993167570: (993167580, 0),
    993167580: (401010100, 1),
    993167590: (993167600, 0),
    993167600: (401030600, 2),
}
fieldID = sm.getFieldID()
if fieldID in (HQ_SURROUNDINGS_1, HQ_SURROUNDINGS_2):
    specters = [m for m in chr.getField().getMobs() if m.getTemplateId() != NOVA_SOLDIER]
    if specters:
        sm.chat(NOT_CLEARED)
    elif fieldID == HQ_SURROUNDINGS_1:
        sm.warp(HQ_SURROUNDINGS_2, 0)
    else:
        if sm.hasQuest(TROUBLE_AT_HQ):
            sm.setQuestEx(TROUBLE_AT_HQ, BATTLE_KEY, "1")
        sm.warpInstanceOut(COMMANDER_BARRACKS, 0)
elif fieldID in NEXT:
    sm.warp(NEXT[fieldID][0], NEXT[fieldID][1])
sm.dispose()
