# Land of the Dead : Neglected Cemetary (800022100, 800022105)
NEGLECTED_CEMETARY = 800022100
LOST_SPECTER = 9400037
WAVE_SIZE = 9
HUNTS = {
    800022100: (4650, 7830, 4),
    800022105: (7660, 7660, 10),
}
FIGHT_SECONDS = 600
LAST_WAVE_TO_EXIT = 2040
BOX_FLIP = 57
THE_GRIEVING_GROTTO = 58739
GRAVE_OF_THE_WANDERING_DEAD = 800022120

field = chr.getField()
if field.getId() == NEGLECTED_CEMETARY:
    if not sm.hasQuest(THE_GRIEVING_GROTTO) and not sm.hasQuestCompleted(THE_GRIEVING_GROTTO):
        sm.startQuest(THE_GRIEVING_GROTTO)
    sm.lockInGameUI(True, False)
    sm.setSpeakerType(3)
    sm.setParam(BOX_FLIP)
    sm.setColor(1)
    sm.sendNext("...So, this is the Land of the Dead?")
    sm.sendSay("I've seen spookier. Let's keep moving.")
    sm.lockInGameUI(False, True)
row = HUNTS.get(field.getId())
if row is not None:
    first, interval, waves = row
    sm.createClock(0, 0, FIGHT_SECONDS)
    sm.sendDelay(first)
    for wave in range(waves):
        if wave > 0:
            sm.sendDelay(interval)
        for i in range(WAVE_SIZE):
            pos = field.getRandomPosOnWalkableFoothold(30, False)
            sm.spawnMob(LOST_SPECTER, pos.getX(), pos.getY())
    sm.sendDelay(LAST_WAVE_TO_EXIT)
    sm.warp(GRAVE_OF_THE_WANDERING_DEAD, 0)
sm.dispose()
