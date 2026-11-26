# Hejin Docks (875001001): the Hejin title card on every arrival
GONE_BUT_NOT_FOR_GOOD = 65950  # its check (Quest.wz infoex chk = 1, "Go to the Dock") is met by arriving here
sm.showFieldEffect("Map/EffectWz2.img/Mukhyun/TextEff")
if sm.hasQuest(GONE_BUT_NOT_FOR_GOOD):
    sm.setQuestEx(GONE_BUT_NOT_FOR_GOOD, "chk", "1")
sm.dispose()
